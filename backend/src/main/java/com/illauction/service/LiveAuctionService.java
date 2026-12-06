package com.illauction.service;

import com.illauction.dto.AuctionActionRequest;
import com.illauction.dto.AuctionSetSelectionRequest;
import com.illauction.entity.*;
import com.illauction.repository.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;

@Service
public class LiveAuctionService {
    private static final BigDecimal FIVE_LAKH = new BigDecimal("0.05");
    private static final BigDecimal TEN_LAKH = new BigDecimal("0.10");
    private static final BigDecimal TWENTY_LAKH = new BigDecimal("0.20");
    private static final BigDecimal TWENTY_FIVE_LAKH = new BigDecimal("0.25");

    private final AuctionRoomRepository roomRepository;
    private final AuctionLotRepository lotRepository;
    private final RoomFranchiseRepository roomFranchiseRepository;
    private final RoomManagerRepository managerRepository;
    private final PlayerRepository playerRepository;
    private final AuctionBidRepository bidRepository;
    private final RoomSquadPlayerRepository squadRepository;
    private final FranchiseRepository franchiseRepository;
    private final AuctionSetControlRepository setControlRepository;

    public LiveAuctionService(
        AuctionRoomRepository roomRepository,
        AuctionLotRepository lotRepository,
        RoomFranchiseRepository roomFranchiseRepository,
        RoomManagerRepository managerRepository,
        PlayerRepository playerRepository,
        AuctionBidRepository bidRepository,
        RoomSquadPlayerRepository squadRepository,
        FranchiseRepository franchiseRepository,
        AuctionSetControlRepository setControlRepository
    ) {
        this.roomRepository = roomRepository;
        this.lotRepository = lotRepository;
        this.roomFranchiseRepository = roomFranchiseRepository;
        this.managerRepository = managerRepository;
        this.playerRepository = playerRepository;
        this.bidRepository = bidRepository;
        this.squadRepository = squadRepository;
        this.franchiseRepository = franchiseRepository;
        this.setControlRepository = setControlRepository;
    }

    @Transactional
    public Map<String, Object> startAuction(String roomCode, String managerKey) {
        AuctionRoom room = lockedRoom(roomCode);
        authenticateManager(room, managerKey);

        if (!"WAITING".equalsIgnoreCase(room.getStatus())) {
            throw new IllegalStateException("This auction has already started or finished.");
        }
        if (!lotRepository.existsByRoomId(room.getId())) {
            throw new IllegalStateException("Generate auction lots before starting the auction.");
        }

        room.setStatus("LIVE");
        roomRepository.save(room);

        AuctionLot firstPending = lotRepository
            .findByRoomIdAndLotStatusOrderByLotNumberAsc(room.getId(), "PENDING")
            .stream().findFirst()
            .orElseThrow(() -> new IllegalStateException("No pending auction lots found."));

        AuctionSetControl firstControl = new AuctionSetControl();
        firstControl.setRoomId(room.getId());
        firstControl.setAuctionRound(firstPending.getAuctionRound());
        firstControl.setCategory(firstPending.getCategory());
        firstControl.setSetNumber(firstPending.getSetNumber());
        firstControl.setHumanParticipation(true);
        firstControl.setStatus("PENDING");
        setControlRepository.save(firstControl);

        Map<String, Object> result = response(
            room, null,
            "Auction ready. Choose whether to participate in or simulate the first set."
        );
        result.put("nextSet", nextSetPreview(room));
        return result;
    }


    @Transactional
    public Map<String, Object> submitSquad(String roomCode, String managerKey) {
        AuctionRoom room = lockedRoom(roomCode);
        RoomManager manager = authenticateManager(room, managerKey);

        if (!"LIVE".equalsIgnoreCase(room.getStatus())) {
            throw new IllegalStateException("Only a live auction squad can be submitted.");
        }

        RoomFranchise team = roomFranchiseRepository
            .findLockedByRoomAndId(room.getId(), manager.getRoomFranchiseId())
            .orElseThrow(() -> new IllegalStateException("Your franchise is not available."));

        if (!Boolean.TRUE.equals(team.getHumanControlled())) {
            throw new IllegalStateException("Only your human-controlled franchise can be submitted.");
        }
        if (Boolean.TRUE.equals(team.getManagerSubmitted())) {
            throw new IllegalStateException("Your squad has already been submitted.");
        }
        if (team.getSquadCount() == null || team.getSquadCount() < room.getMinSquadSize()) {
            throw new IllegalStateException(
                "Your squad needs " + room.getMinSquadSize() + " players before submission."
            );
        }
        if (team.getSquadCount() > room.getMaxSquadSize()) {
            throw new IllegalStateException("Your squad exceeds the maximum squad size.");
        }

        team.setManagerSubmitted(true);
        roomFranchiseRepository.save(team);

        room.setAutoSimulate(true);
        roomRepository.save(room);

        AuctionLot current = lotRepository
            .findByRoomIdAndLotStatusOrderByLotNumberAsc(room.getId(), "LIVE")
            .stream().findFirst().orElse(null);

        AuctionSetControl active = setControlRepository
            .findByRoomIdAndStatusOrderByIdAsc(room.getId(), "ACTIVE")
            .stream().findFirst().orElse(null);

        if (current != null && active == null) {
            active = activateSimulationSet(room, current);
        }

        if (active != null) {
            active.setHumanParticipation(false);
            active.setExcludedRoomFranchiseId(null);
            setControlRepository.save(active);
        } else if (current == null) {
            AuctionLot first = lotRepository
                .findByRoomIdAndLotStatusOrderByLotNumberAsc(room.getId(), "PENDING")
                .stream().findFirst().orElse(null);

            if (first != null) {
                active = activateSimulationSet(room, first);
                current = nominateLotInSet(room, active);
            } else {
                current = nominateNext(room);
                if (current != null) active = activateSimulationSet(room, current);
            }
        }

        Map<String, Object> result = response(
            room, current,
            "Squad submitted. AI management has taken over your franchise and the remaining auction."
        );
        result.put("managerSubmitted", true);
        result.put("autoSimulate", true);
        result.put("activeSet", active == null ? null : setDetails(active, room));
        return result;
    }

    @Transactional
    public Map<String, Object> simulateAll(String roomCode, String managerKey) {
        AuctionRoom room = lockedRoom(roomCode);
        authenticateManager(room, managerKey);

        if (!"LIVE".equalsIgnoreCase(room.getStatus())) {
            throw new IllegalStateException("Only a live auction can be simulated.");
        }

        room.setAutoSimulate(true);
        roomRepository.save(room);

        AuctionLot live = lotRepository
            .findByRoomIdAndLotStatusOrderByLotNumberAsc(room.getId(), "LIVE")
            .stream().findFirst().orElse(null);

        AuctionSetControl active = setControlRepository
            .findByRoomIdAndStatusOrderByIdAsc(room.getId(), "ACTIVE")
            .stream().findFirst().orElse(null);

        if (live == null && room.getNextLotAt() != null) {
            return response(room, null,
                "Simulate All enabled. AI continues after the intermission.");
        }

        if (live != null && active == null) {
            active = activateSimulationSet(room, live);
        }

        if (active != null) {
            active.setHumanParticipation(false);
            active.setExcludedRoomFranchiseId(null);
            setControlRepository.save(active);
        } else {
            AuctionLot first = lotRepository
                .findByRoomIdAndLotStatusOrderByLotNumberAsc(room.getId(), "PENDING")
                .stream().findFirst().orElse(null);

            if (first != null) {
                active = activateSimulationSet(room, first);
                live = nominateLotInSet(room, active);
            } else {
                live = nominateNext(room);
                if (live != null) active = activateSimulationSet(room, live);
            }
        }

        Map<String, Object> result = response(
            room, live, Boolean.TRUE.equals(room.getAutoSimulate())
                ? "Simulate All enabled. AI will run the remaining sets and unsold round."
                : "Simulation started."
        );
        result.put("activeSet", active == null ? null : setDetails(active, room));
        result.put("autoSimulate", room.getAutoSimulate());
        return result;
    }

    private AuctionSetControl activateSimulationSet(AuctionRoom room, AuctionLot lot) {
        AuctionSetControl control = setControlRepository
            .findByRoomIdAndAuctionRoundAndCategoryAndSetNumber(
                room.getId(), lot.getAuctionRound(), lot.getCategory(), lot.getSetNumber()
            ).orElseGet(AuctionSetControl::new);

        control.setRoomId(room.getId());
        control.setAuctionRound(lot.getAuctionRound());
        control.setCategory(lot.getCategory());
        control.setSetNumber(lot.getSetNumber());
        control.setHumanParticipation(false);
        control.setExcludedRoomFranchiseId(null);
        control.setStatus("ACTIVE");
        return setControlRepository.save(control);
    }

    private AuctionLot advanceSimulatedAuction(AuctionRoom room) {
        if (!Boolean.TRUE.equals(room.getAutoSimulate())) return null;

        AuctionLot first = lotRepository
            .findByRoomIdAndLotStatusOrderByLotNumberAsc(room.getId(), "PENDING")
            .stream().findFirst().orElse(null);

        if (first == null) {
            AuctionLot retry = nominateNext(room);
            if (retry == null) return null;
            activateSimulationSet(room, retry);
            return retry;
        }

        AuctionSetControl control = activateSimulationSet(room, first);
        return nominateLotInSet(room, control);
    }

    @Transactional
    public Map<String, Object> advanceToNextPlayer(String roomCode, String managerKey) {
        AuctionRoom room = lockedRoom(roomCode);
        authenticateManager(room, managerKey);

        if (!"LIVE".equalsIgnoreCase(room.getStatus())) {
            throw new IllegalStateException("The auction is not live.");
        }

        boolean liveLotExists = lotRepository
            .findByRoomIdAndLotStatusOrderByLotNumberAsc(room.getId(), "LIVE")
            .stream().findFirst().isPresent();

        if (liveLotExists) {
            throw new IllegalStateException("The current player is still being auctioned.");
        }
        if (room.getNextLotAt() == null) {
            throw new IllegalStateException("There is no next-player transition waiting.");
        }
        if (OffsetDateTime.now().isBefore(room.getNextLotAt())) {
            throw new IllegalStateException("Please wait for the intermission to finish.");
        }

        room.setNextLotAt(null);
        roomRepository.save(room);
        advanceAfterClose(room);

        AuctionLot next = lotRepository
            .findByRoomIdAndLotStatusOrderByLotNumberAsc(room.getId(), "LIVE")
            .stream().findFirst().orElse(null);

        return response(room, next, next == null
            ? "Transition complete. The next auction set is ready."
            : "Next player nominated. Bidding is open.");
    }

    @Transactional
    public Map<String, Object> pauseAuction(String roomCode, String managerKey) {
        AuctionRoom room = lockedRoom(roomCode);
        authenticateManager(room, managerKey);

        if (!"LIVE".equalsIgnoreCase(room.getStatus())) {
            throw new IllegalStateException("Only a live auction can be paused.");
        }

        AuctionLot lot = lotRepository
            .findByRoomIdAndLotStatusOrderByLotNumberAsc(room.getId(), "LIVE")
            .stream().findFirst().orElse(null);

        int remaining = room.getBidTimerSeconds();
        if (lot != null && lot.getNominatedAt() != null) {
            OffsetDateTime deadline = lot.getNominatedAt()
                .plusSeconds(room.getBidTimerSeconds());
            remaining = Math.max(0, (int) Math.ceil(
                java.time.Duration.between(OffsetDateTime.now(), deadline).toMillis() / 1000.0
            ));
        }

        room.setPausedRemainingSeconds(remaining);
        room.setStatus("PAUSED");
        roomRepository.save(room);

        Map<String, Object> result = response(room, lot, "Auction paused.");
        result.put("pausedRemainingSeconds", remaining);
        return result;
    }

    @Transactional
    public Map<String, Object> resumeAuction(String roomCode, String managerKey) {
        AuctionRoom room = lockedRoom(roomCode);
        authenticateManager(room, managerKey);

        if (!"PAUSED".equalsIgnoreCase(room.getStatus())) {
            throw new IllegalStateException("This auction is not paused.");
        }

        AuctionLot lot = lotRepository
            .findByRoomIdAndLotStatusOrderByLotNumberAsc(room.getId(), "LIVE")
            .stream().findFirst().orElse(null);

        if (lot != null) {
            int remaining = room.getPausedRemainingSeconds() == null
                ? room.getBidTimerSeconds()
                : Math.max(0, Math.min(room.getBidTimerSeconds(),
                    room.getPausedRemainingSeconds()));
            lot.setNominatedAt(OffsetDateTime.now().minusSeconds(
                room.getBidTimerSeconds() - remaining
            ));
            lotRepository.save(lot);
        }

        room.setPausedRemainingSeconds(null);
        room.setStatus("LIVE");
        roomRepository.save(room);

        if (lot == null && Boolean.TRUE.equals(room.getAutoSimulate())) {
            lot = advanceSimulatedAuction(room);
        }

        return response(room, lot, "Auction resumed.");
    }

    @Transactional
    public Map<String, Object> skipPlayer(String roomCode, Long lotId, String managerKey) {
        AuctionRoom room = lockedRoom(roomCode);
        authenticateManager(room, managerKey);

        if (!"LIVE".equalsIgnoreCase(room.getStatus())) {
            throw new IllegalStateException("The auction is not live.");
        }

        AuctionLot lot = lotRepository.findLockedLot(room.getId(), lotId)
            .orElseThrow(() -> new IllegalArgumentException("Auction lot not found."));

        if (!"LIVE".equalsIgnoreCase(lot.getLotStatus())) {
            throw new IllegalStateException("This player is no longer open for bidding.");
        }

        lot.setLotStatus("WITHDRAWN");
        lot.setClosedAt(OffsetDateTime.now());
        lotRepository.save(lot);

        AuctionSetControl activeControl = setControlRepository
            .findByRoomIdAndStatusOrderByIdAsc(room.getId(), "ACTIVE")
            .stream()
            .filter(c -> Objects.equals(c.getAuctionRound(), lot.getAuctionRound()))
            .filter(c -> Objects.equals(c.getCategory(), lot.getCategory()))
            .filter(c -> Objects.equals(c.getSetNumber(), lot.getSetNumber()))
            .findFirst().orElse(null);

        AuctionLot next = null;
        if (activeControl != null) {
            next = nominateLotInSet(room, activeControl);
            if (next == null) {
                activeControl.setStatus("COMPLETED");
                setControlRepository.save(activeControl);
                if (Boolean.TRUE.equals(room.getAutoSimulate())) {
                    next = advanceSimulatedAuction(room);
                }
            }
        } else if (Boolean.TRUE.equals(room.getAutoSimulate())) {
            next = advanceSimulatedAuction(room);
        } else if (setControlRepository.findByRoomIdOrderByIdAsc(room.getId()).isEmpty()) {
            next = nominateNext(room);
        }

        Map<String, Object> result = response(
            room, next, "Player skipped. The player has been withdrawn from this auction."
        );
        result.put("activeSet", activeControl == null ? null : setDetails(activeControl, room));
        result.put("nextSet", next == null ? nextSetPreview(room) : null);
        return result;
    }

    @Transactional
    public Map<String, Object> selectSet(
        String roomCode, AuctionSetSelectionRequest request
    ) {
        AuctionRoom room = lockedRoom(roomCode);
        RoomManager manager = authenticateManager(room, request.managerKey());

        if (!"LIVE".equalsIgnoreCase(room.getStatus())) {
            throw new IllegalStateException("The auction is not live.");
        }
        if (lotRepository.findByRoomIdAndLotStatusOrderByLotNumberAsc(room.getId(), "LIVE")
            .stream().findFirst().isPresent()) {
            throw new IllegalStateException("The current set is still in progress.");
        }
        if (!setControlRepository.findByRoomIdAndStatusOrderByIdAsc(room.getId(), "ACTIVE").isEmpty()) {
            throw new IllegalStateException("Finish the active set before selecting another.");
        }

        String mode = request.participationMode() == null
            ? "" : request.participationMode().trim().toUpperCase(Locale.ROOT);
        if (!"PARTICIPATE".equals(mode) && !"SIMULATE".equals(mode)) {
            throw new IllegalArgumentException("Choose PARTICIPATE or SIMULATE.");
        }

        AuctionLot first = lotRepository
            .findByRoomIdAndLotStatusOrderByLotNumberAsc(room.getId(), "PENDING")
            .stream().findFirst()
            .orElseThrow(() -> new IllegalStateException("There are no pending sets available."));

        AuctionSetControl control = setControlRepository
            .findByRoomIdAndAuctionRoundAndCategoryAndSetNumber(
                room.getId(), first.getAuctionRound(),
                first.getCategory(), first.getSetNumber()
            ).orElseGet(AuctionSetControl::new);
        control.setRoomId(room.getId());
        control.setAuctionRound(first.getAuctionRound());
        control.setCategory(first.getCategory());
        control.setSetNumber(first.getSetNumber());
        control.setHumanParticipation("PARTICIPATE".equals(mode));
        control.setExcludedRoomFranchiseId(
            "SIMULATE".equals(mode) ? manager.getRoomFranchiseId() : null
        );
        control.setStatus("ACTIVE");
        setControlRepository.save(control);

        AuctionLot nominated = nominateLotInSet(room, control);
        Map<String, Object> result = response(
            room, nominated,
            "Set started: " + control.getAuctionRound() + " / " +
            control.getCategory() + " / Set " + control.getSetNumber() +
            (control.getHumanParticipation() ? " — your franchise participates." :
                " — your franchise is excluded; AI franchises continue bidding.")
        );
        result.put("activeSet", setDetails(control, room));
        return result;
    }

    private AuctionLot nominateLotInSet(AuctionRoom room, AuctionSetControl control) {
        AuctionLot next = lotRepository.findByRoomIdAndLotStatusOrderByLotNumberAsc(
            room.getId(), "PENDING"
        ).stream()
            .filter(l -> Objects.equals(l.getAuctionRound(), control.getAuctionRound()))
            .filter(l -> Objects.equals(l.getCategory(), control.getCategory()))
            .filter(l -> Objects.equals(l.getSetNumber(), control.getSetNumber()))
            .findFirst().orElse(null);

        if (next == null) return null;
        next.setLotStatus("LIVE");
        next.setNominatedAt(OffsetDateTime.now());
        next.setCurrentBid(null);
        next.setLeadingRoomFranchiseId(null);
        lotRepository.save(next);
        return next;
    }

    private Map<String, Object> setDetails(AuctionSetControl control, AuctionRoom room) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("round", control.getAuctionRound());
        data.put("category", control.getCategory());
        data.put("setNumber", control.getSetNumber());
        data.put("participationMode",
            Boolean.TRUE.equals(control.getHumanParticipation()) ? "PARTICIPATE" : "SIMULATE");
        data.put("status", control.getStatus());
        data.put("excludedRoomFranchiseId", control.getExcludedRoomFranchiseId());
        data.put("playerCount", lotRepository.findByRoomIdOrderByLotNumberAsc(room.getId())
            .stream()
            .filter(l -> Objects.equals(l.getAuctionRound(), control.getAuctionRound()))
            .filter(l -> Objects.equals(l.getCategory(), control.getCategory()))
            .filter(l -> Objects.equals(l.getSetNumber(), control.getSetNumber()))
            .count());
        return data;
    }

    private Map<String, Object> nextSetPreview(AuctionRoom room) {
        AuctionLot next = lotRepository
            .findByRoomIdAndLotStatusOrderByLotNumberAsc(room.getId(), "PENDING")
            .stream().findFirst().orElse(null);
        if (next == null) return null;

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("round", next.getAuctionRound());
        data.put("category", next.getCategory());
        data.put("setNumber", next.getSetNumber());
        data.put("playerCount", lotRepository.findByRoomIdOrderByLotNumberAsc(room.getId())
            .stream()
            .filter(l -> "PENDING".equals(l.getLotStatus()))
            .filter(l -> Objects.equals(l.getAuctionRound(), next.getAuctionRound()))
            .filter(l -> Objects.equals(l.getCategory(), next.getCategory()))
            .filter(l -> Objects.equals(l.getSetNumber(), next.getSetNumber()))
            .count());
        data.put("players", lotRepository.findByRoomIdOrderByLotNumberAsc(room.getId())
            .stream()
            .filter(l -> "PENDING".equals(l.getLotStatus()))
            .filter(l -> Objects.equals(l.getAuctionRound(), next.getAuctionRound()))
            .filter(l -> Objects.equals(l.getCategory(), next.getCategory()))
            .filter(l -> Objects.equals(l.getSetNumber(), next.getSetNumber()))
            .map(l -> {
                Player player = playerRepository.findById(l.getPlayerId()).orElse(null);
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("lotNumber", l.getLotNumber());
                item.put("playerName", player == null ? "Unknown" : player.getFullName());
                item.put("country", player == null ? null : player.getCountry());
                item.put("primaryRole", player == null ? null : player.getPrimaryRole());
                item.put("photoUrl", player == null ? null : player.getPhotoUrl());
                item.put("internationalStatus", player == null ? null : player.getInternationalStatus());
                item.put("playerCategory", player == null ? null : player.getPlayerCategory());
                item.put("auctionGroup", player == null ? null : player.getAuctionGroup());
                item.put("basePrice", l.getOpeningPrice());
                return item;
            })
            .toList());
        return data;
    }

    @Transactional
    public Map<String, Object> placeBid(
        String roomCode, Long lotId, AuctionActionRequest request
    ) {
        AuctionRoom room = lockedRoom(roomCode);
        RoomManager manager = authenticateManager(room, request.managerKey());

        if (!"LIVE".equalsIgnoreCase(room.getStatus())) {
            throw new IllegalStateException("The auction is not live.");
        }

        AuctionLot lot = lotRepository.findLockedLot(room.getId(), lotId)
            .orElseThrow(() -> new IllegalArgumentException("Auction lot not found in this room."));

        if (!"LIVE".equalsIgnoreCase(lot.getLotStatus())) {
            throw new IllegalStateException("This player is not currently open for bidding.");
        }

        OffsetDateTime deadline = lot.getNominatedAt()
            .plusSeconds(room.getBidTimerSeconds());
        if (!OffsetDateTime.now().isBefore(deadline)) {
            throw new IllegalStateException("Bidding time has expired. The auctioneer is closing this lot.");
        }

        BigDecimal expected = lot.getCurrentBid() == null
            ? lot.getOpeningPrice()
            : lot.getCurrentBid().add(incrementFor(lot.getCurrentBid()));

        BigDecimal amount = request.amount();
        if (amount == null || amount.compareTo(expected) != 0) {
            throw new IllegalArgumentException(
                "The next valid bid is ₹" + expected + " Cr."
            );
        }

        RoomFranchise team = roomFranchiseRepository
            .findLockedByRoomAndId(room.getId(), manager.getRoomFranchiseId())
            .orElseThrow(() -> new IllegalStateException("Your franchise is not available."));

        if (Boolean.TRUE.equals(team.getManagerSubmitted())) {
            throw new IllegalStateException("Your squad has been submitted. AI management has taken over.");
        }

        if (Boolean.TRUE.equals(room.getAutoSimulate())
            && Boolean.TRUE.equals(team.getHumanControlled())) {
            throw new IllegalStateException("Your franchise is excluded while Simulate All is running.");
        }

        if (team.getSquadCount() >= room.getMaxSquadSize()) {
            throw new IllegalStateException("Your squad already has 18 players.");
        }
        if (team.getRemainingPurse().compareTo(amount) < 0) {
            throw new IllegalStateException("Insufficient remaining purse.");
        }

        AuctionSetControl activeControl = setControlRepository
            .findByRoomIdAndStatusOrderByIdAsc(room.getId(), "ACTIVE")
            .stream().filter(c -> Objects.equals(c.getAuctionRound(), lot.getAuctionRound()))
            .filter(c -> Objects.equals(c.getCategory(), lot.getCategory()))
            .filter(c -> Objects.equals(c.getSetNumber(), lot.getSetNumber()))
            .findFirst().orElse(null);
        if (activeControl != null
            && !Boolean.TRUE.equals(activeControl.getHumanParticipation())
            && Objects.equals(activeControl.getExcludedRoomFranchiseId(), manager.getRoomFranchiseId())) {
            throw new IllegalStateException("Your franchise chose to simulate this set and cannot bid on its players.");
        }

        Player player = playerRepository.findById(lot.getPlayerId())
            .orElseThrow(() -> new IllegalStateException("Player record not found."));

        boolean overseas = "OVERSEAS".equalsIgnoreCase(player.getInternationalStatus());
        if (overseas && team.getOverseasCount() >= room.getMaxOverseasSquad()) {
            throw new IllegalStateException("Your franchise has reached its overseas-player limit.");
        }

        if (Objects.equals(lot.getLeadingRoomFranchiseId(), team.getId())) {
            throw new IllegalStateException("Your franchise is already the highest bidder.");
        }

        AuctionBid bid = new AuctionBid();
        bid.setRoomId(room.getId());
        bid.setLotId(lot.getId());
        bid.setRoomFranchiseId(team.getId());
        bid.setRoomManagerId(manager.getId());
        bid.setBidAmount(amount);
        bid.setBidType("HUMAN");
        bidRepository.save(bid);

        lot.setCurrentBid(amount);
        lot.setLeadingRoomFranchiseId(team.getId());
        lot.setNominatedAt(OffsetDateTime.now());
        lotRepository.save(lot);

        return response(room, lot, "Bid accepted.");
    }

    @Transactional(readOnly = true)
    public Map<String, Object> liveState(String roomCode) {
        AuctionRoom room = roomRepository.findByRoomCodeIgnoreCase(roomCode)
            .orElseThrow(() -> new IllegalArgumentException("Auction room not found."));

        List<Map<String, Object>> teams = roomFranchiseRepository.findByRoomId(room.getId())
            .stream().map(team -> {
                Franchise franchise = franchiseRepository.findById(team.getFranchiseId())
                    .orElseThrow(() -> new IllegalStateException("Franchise record missing."));
                return Map.<String, Object>of(
                    "roomFranchiseId", team.getId(),
                    "franchise", franchise.getShortName(),
                    "name", franchise.getName(),
                    "humanControlled", team.getHumanControlled(),
                    "managerSubmitted", Boolean.TRUE.equals(team.getManagerSubmitted()),
                    "remainingPurse", team.getRemainingPurse(),
                    "squadCount", team.getSquadCount(),
                    "overseasCount", team.getOverseasCount(),
                    "remainingRtmCards", team.getRemainingRtmCards(),
                    "squad", squadRepository.findByRoomIdAndRoomFranchiseId(room.getId(), team.getId())
                        .stream().map(sp -> {
                            Player p = playerRepository.findById(sp.getPlayerId()).orElse(null);
                            Map<String, Object> item = new LinkedHashMap<>();
                            item.put("playerId", sp.getPlayerId());
                            item.put("playerName", p == null ? "Unknown" : p.getFullName());
                            item.put("country", p == null ? "Unknown" : p.getCountry());
                            item.put("role", p == null ? "Unknown" : p.getPrimaryRole());
                            item.put("purchasePrice", sp.getPurchasePrice());
                            item.put("overseas", sp.getOverseas());
                            item.put("acquisitionType", sp.getAcquisitionType());
                            return item;
                        }).toList()
                );
            }).toList();

        AuctionLot live = lotRepository
            .findByRoomIdAndLotStatusOrderByLotNumberAsc(room.getId(), "LIVE")
            .stream().findFirst().orElse(null);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("roomCode", room.getRoomCode());
        result.put("status", room.getStatus());
        result.put("autoSimulate", room.getAutoSimulate());
        result.put("bidTimerSeconds", room.getBidTimerSeconds());
        result.put("currentLot", lotDetails(live));
        result.put("nextLotAt", room.getNextLotAt());
        result.put("lastClosed", live == null && room.getNextLotAt() != null
            ? lastClosedDetails(room, teams) : null);
        AuctionSetControl activeSet = setControlRepository
            .findByRoomIdAndStatusOrderByIdAsc(room.getId(), "ACTIVE")
            .stream().findFirst().orElse(null);
        result.put("activeSet", activeSet == null ? null : setDetails(activeSet, room));
        result.put("nextSet", live == null ? nextSetPreview(room) : null);
        result.put("franchises", teams);

        List<Map<String, Object>> soldPlayers = lotRepository
            .findByRoomIdOrderByLotNumberAsc(room.getId()).stream()
            .filter(l -> "SOLD".equals(l.getLotStatus()))
            .map(l -> {
                Player p = playerRepository.findById(l.getPlayerId()).orElse(null);
                Map<String, Object> item = new LinkedHashMap<>();
                Map<String, Object> winner = teams.stream()
                    .filter(t -> Objects.equals(t.get("roomFranchiseId"), l.getLeadingRoomFranchiseId()))
                    .findFirst().orElse(null);
                item.put("lotNumber", l.getLotNumber());
                item.put("playerName", p == null ? "Unknown" : p.getFullName());
                item.put("role", p == null ? "Unknown" : p.getPrimaryRole());
                item.put("country", p == null ? "Unknown" : p.getCountry());
                item.put("photoUrl", p == null ? null : p.getPhotoUrl());
                item.put("winningTeam", winner == null ? "Unknown" : winner.get("franchise"));
                item.put("winningTeamName", winner == null ? "Unknown" : winner.get("name"));
                item.put("purchasePrice", l.getCurrentBid());
                item.put("closedAt", l.getClosedAt());
                return item;
            }).toList();
        result.put("soldPlayers", soldPlayers);

        result.put("soldCount", lotRepository.findByRoomIdOrderByLotNumberAsc(room.getId())
            .stream().filter(l -> "SOLD".equals(l.getLotStatus())).count());
        result.put("unsoldCount", lotRepository.findByRoomIdOrderByLotNumberAsc(room.getId())
            .stream().filter(l -> "UNSOLD".equals(l.getLotStatus())).count());
        return result;
    }

    private static final int INTERMISSION_SECONDS = 6;

    @Scheduled(fixedDelay = 500)
    @Transactional
    public void processExpiredLots() {
        for (AuctionRoom candidate : roomRepository.findByStatus("LIVE")) {
            try {
                closeIfExpired(candidate.getRoomCode());
            } catch (Exception ignored) {
                // A concurrent bid or another scheduler pass may have changed this lot.
            }
        }
    }

    @Transactional
    public void closeIfExpired(String roomCode) {
        AuctionRoom room = roomRepository.findLockedByRoomCode(roomCode).orElse(null);
        if (room == null || !"LIVE".equalsIgnoreCase(room.getStatus())) return;

        AuctionLot lot = lotRepository
            .findByRoomIdAndLotStatusOrderByLotNumberAsc(room.getId(), "LIVE")
            .stream().findFirst().orElse(null);
        if (lot == null) {
            if (room.getNextLotAt() != null) {
                // Wait for the manager to request the next player.
                return;
            }
            if (Boolean.TRUE.equals(room.getAutoSimulate())) {
                if (setControlRepository.findByRoomIdAndStatusOrderByIdAsc(
                    room.getId(), "ACTIVE").isEmpty()) {
                    advanceSimulatedAuction(room);
                }
            } else if (setControlRepository.findByRoomIdOrderByIdAsc(room.getId()).isEmpty()) {
                nominateNext(room);
            }
            return;
        }

        lot = lotRepository.findLockedLot(room.getId(), lot.getId()).orElse(null);
        if (lot == null || !"LIVE".equals(lot.getLotStatus())) return;

        if (OffsetDateTime.now().isBefore(lot.getNominatedAt()
            .plusSeconds(room.getBidTimerSeconds()))) return;

        closeLot(room, lot);
        room.setNextLotAt(OffsetDateTime.now().plusSeconds(INTERMISSION_SECONDS));
        roomRepository.save(room);
    }

    private void advanceAfterClose(AuctionRoom room) {
        AuctionSetControl activeControl = setControlRepository
            .findByRoomIdAndStatusOrderByIdAsc(room.getId(), "ACTIVE")
            .stream().findFirst().orElse(null);

        if (activeControl == null) {
            if (Boolean.TRUE.equals(room.getAutoSimulate())) {
                advanceSimulatedAuction(room);
            } else if (setControlRepository.findByRoomIdOrderByIdAsc(room.getId()).isEmpty()) {
                nominateNext(room);
            }
        } else {
            AuctionLot nextInSet = nominateLotInSet(room, activeControl);
            if (nextInSet == null) {
                activeControl.setStatus("COMPLETED");
                setControlRepository.save(activeControl);
                if (Boolean.TRUE.equals(room.getAutoSimulate())) {
                    advanceSimulatedAuction(room);
                }
            }
        }
    }

    private void closeLot(AuctionRoom room, AuctionLot lot) {
        if (lot.getLeadingRoomFranchiseId() == null || lot.getCurrentBid() == null) {
            lot.setLotStatus("UNSOLD");
        } else {
            RoomFranchise winner = roomFranchiseRepository
                .findLockedByRoomAndId(room.getId(), lot.getLeadingRoomFranchiseId())
                .orElseThrow(() -> new IllegalStateException("Winning franchise not found."));
            Player player = playerRepository.findById(lot.getPlayerId())
                .orElseThrow(() -> new IllegalStateException("Player record not found."));

            boolean overseas = "OVERSEAS".equalsIgnoreCase(player.getInternationalStatus());
            if (winner.getSquadCount() >= room.getMaxSquadSize()
                || winner.getRemainingPurse().compareTo(lot.getCurrentBid()) < 0
                || (overseas && winner.getOverseasCount() >= room.getMaxOverseasSquad())) {
                lot.setLotStatus("UNSOLD");
            } else {
                winner.setRemainingPurse(winner.getRemainingPurse().subtract(lot.getCurrentBid()));
                winner.setSquadCount(winner.getSquadCount() + 1);
                if (overseas) winner.setOverseasCount(winner.getOverseasCount() + 1);
                roomFranchiseRepository.save(winner);

                RoomSquadPlayer squadPlayer = new RoomSquadPlayer();
                squadPlayer.setRoomId(room.getId());
                squadPlayer.setRoomFranchiseId(winner.getId());
                squadPlayer.setPlayerId(player.getId());
                squadPlayer.setLotId(lot.getId());
                squadPlayer.setPurchasePrice(lot.getCurrentBid());
                squadPlayer.setAcquisitionType("AUCTION");
                squadPlayer.setOverseas(overseas);
                squadRepository.save(squadPlayer);

                lot.setLotStatus("SOLD");
            }
        }
        lot.setClosedAt(OffsetDateTime.now());
        lotRepository.save(lot);
    }

    private AuctionLot nominateNext(AuctionRoom room) {
        AuctionLot next = lotRepository
            .findByRoomIdAndLotStatusOrderByLotNumberAsc(room.getId(), "PENDING")
            .stream().findFirst().orElse(null);

        if (next == null) {
            List<AuctionLot> all = lotRepository.findByRoomIdOrderByLotNumberAsc(room.getId());
            boolean unsoldRoundExists = all.stream()
                .anyMatch(l -> "UNSOLD".equalsIgnoreCase(l.getAuctionRound()));

            if (!unsoldRoundExists) {
                List<AuctionLot> unsold = all.stream()
                    .filter(l -> "UNSOLD".equalsIgnoreCase(l.getLotStatus()))
                    .filter(l -> !"UNSOLD".equalsIgnoreCase(l.getAuctionRound()))
                    .toList();

                int number = all.stream().mapToInt(AuctionLot::getLotNumber).max().orElse(0) + 1;
                for (AuctionLot old : unsold) {
                    AuctionLot retry = new AuctionLot();
                    retry.setRoomId(room.getId());
                    retry.setPlayerId(old.getPlayerId());
                    retry.setLotNumber(number++);
                    retry.setAuctionRound("UNSOLD");
                    retry.setCategory(old.getCategory());
                    retry.setSetNumber(old.getSetNumber());
                    retry.setLotStatus("PENDING");
                    retry.setOpeningPrice(old.getOpeningPrice());
                    lotRepository.save(retry);
                }
                if (!unsold.isEmpty()) {
                    return nominateNext(room);
                }
            }

            boolean allSquadsComplete = !roomFranchiseRepository.findByRoomId(room.getId()).isEmpty()
                && roomFranchiseRepository.findByRoomId(room.getId()).stream()
                    .allMatch(team -> team.getSquadCount() != null
                        && team.getSquadCount() >= room.getMinSquadSize());

            if (allSquadsComplete) {
                room.setStatus("COMPLETED");
            } else {
                room.setStatus("PAUSED");
                room.setAutoSimulate(false);
                room.setPausedRemainingSeconds(null);
            }
            roomRepository.save(room);
            return null;
        }

        next.setLotStatus("LIVE");
        next.setNominatedAt(OffsetDateTime.now());
        next.setCurrentBid(null);
        next.setLeadingRoomFranchiseId(null);
        lotRepository.save(next);
        return next;
    }

    private BigDecimal incrementFor(BigDecimal current) {
        if (current.compareTo(new BigDecimal("1.00")) < 0) return FIVE_LAKH;
        if (current.compareTo(new BigDecimal("2.00")) < 0) return TEN_LAKH;
        if (current.compareTo(new BigDecimal("5.00")) < 0) return TWENTY_LAKH;
        return TWENTY_FIVE_LAKH;
    }

    private RoomManager authenticateManager(AuctionRoom room, String key) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("Manager key is required.");
        }
        RoomManager manager = managerRepository
            .findByRoomIdAndManagerKey(room.getId(), key.trim())
            .orElseThrow(() -> new IllegalArgumentException("Invalid manager key."));
        if (!"MANAGER".equalsIgnoreCase(manager.getManagerRole())) {
            throw new IllegalStateException("Only the franchise manager can place bids.");
        }
        return manager;
    }

    private AuctionRoom lockedRoom(String roomCode) {
        if (roomCode == null || roomCode.isBlank()) {
            throw new IllegalArgumentException("Room code is required.");
        }
        return roomRepository.findLockedByRoomCode(roomCode.trim())
            .orElseThrow(() -> new IllegalArgumentException("Auction room not found."));
    }

    private Map<String, Object> response(AuctionRoom room, AuctionLot lot, String message) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("roomCode", room.getRoomCode());
        result.put("status", room.getStatus());
        result.put("message", message);
        result.put("currentLot", lotDetails(lot));
        result.put("nextLotAt", room.getNextLotAt());
        return result;
    }

    private Map<String, Object> lastClosedDetails(AuctionRoom room, List<Map<String, Object>> teams) {
        AuctionLot lot = lotRepository.findByRoomIdOrderByLotNumberAsc(room.getId()).stream()
            .filter(l -> l.getClosedAt() != null)
            .max(java.util.Comparator.comparing(AuctionLot::getClosedAt))
            .orElse(null);
        if (lot == null) return null;
        Player p = playerRepository.findById(lot.getPlayerId()).orElse(null);
        Map<String, Object> winner = teams.stream()
            .filter(t -> Objects.equals(t.get("roomFranchiseId"), lot.getLeadingRoomFranchiseId()))
            .findFirst().orElse(null);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("status", lot.getLotStatus());
        out.put("lotNumber", lot.getLotNumber());
        out.put("playerName", p == null ? "Unknown" : p.getFullName());
        out.put("role", p == null ? null : p.getPrimaryRole());
        out.put("country", p == null ? null : p.getCountry());
        out.put("photoUrl", p == null ? null : p.getPhotoUrl());
        out.put("price", lot.getCurrentBid());
        out.put("winningTeam", winner == null ? null : winner.get("franchise"));
        out.put("winningTeamName", winner == null ? null : winner.get("name"));
        return out;
    }

    private Map<String, Object> lotDetails(AuctionLot lot) {
        if (lot == null) return null;
        Player player = playerRepository.findById(lot.getPlayerId()).orElse(null);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("lotId", lot.getId());
        result.put("lotNumber", lot.getLotNumber());
        result.put("playerId", lot.getPlayerId());
        result.put("playerName", player == null ? "Unknown" : player.getFullName());
        result.put("country", player == null ? null : player.getCountry());
        result.put("primaryRole", player == null ? null : player.getPrimaryRole());
        result.put("photoUrl", player == null ? null : player.getPhotoUrl());
        result.put("internationalStatus", player == null ? null : player.getInternationalStatus());
        result.put("basePrice", lot.getOpeningPrice());
        result.put("currentBid", lot.getCurrentBid());
        result.put("leadingRoomFranchiseId", lot.getLeadingRoomFranchiseId());
        result.put("status", lot.getLotStatus());
        result.put("nominatedAt", lot.getNominatedAt());
        return result;
    }
}
