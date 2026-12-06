package com.illauction.service;

import com.illauction.entity.AuctionBid;
import com.illauction.entity.*;
import com.illauction.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.*;

@Service
public class AiBiddingService {

    private static final Logger log = LoggerFactory.getLogger(AiBiddingService.class);

    private static final BigDecimal FIVE_LAKH = new BigDecimal("0.05");
    private static final BigDecimal TEN_LAKH = new BigDecimal("0.10");
    private static final BigDecimal TWENTY_LAKH = new BigDecimal("0.20");
    private static final BigDecimal TWENTY_FIVE_LAKH = new BigDecimal("0.25");
    private static final BigDecimal MINIMUM_RESERVE = new BigDecimal("0.30");

    private final AuctionRoomRepository roomRepository;
    private final AuctionLotRepository lotRepository;
    private final RoomFranchiseRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final AuctionBidRepository bidRepository;
    private final RoomSquadPlayerRepository squadRepository;
    private final AiFranchisePriorityTargetRepository targetRepository;
    private final FranchiseRepository franchiseRepository;

    public AiBiddingService(
        AuctionRoomRepository roomRepository,
        AuctionLotRepository lotRepository,
        RoomFranchiseRepository teamRepository,
        PlayerRepository playerRepository,
        AuctionBidRepository bidRepository,
        RoomSquadPlayerRepository squadRepository,
        AiFranchisePriorityTargetRepository targetRepository,
        FranchiseRepository franchiseRepository
    ) {
        this.roomRepository = roomRepository;
        this.lotRepository = lotRepository;
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
        this.bidRepository = bidRepository;
        this.squadRepository = squadRepository;
        this.targetRepository = targetRepository;
        this.franchiseRepository = franchiseRepository;
    }

    @Scheduled(fixedDelay = 700)
    @Transactional
    public void processAiBids() {
        for (AuctionRoom candidate : roomRepository.findByStatus("LIVE")) {
            try {
                processRoom(candidate.getRoomCode());
            } catch (Exception e) {
                log.error("AI bidding failed for room {}", candidate.getRoomCode(), e);
            }
        }
    }

    private void processRoom(String roomCode) {
        AuctionRoom room = roomRepository.findLockedByRoomCode(roomCode).orElse(null);
        if (room == null || !"LIVE".equalsIgnoreCase(room.getStatus())) return;

        AuctionLot current = lotRepository
            .findByRoomIdAndLotStatusOrderByLotNumberAsc(room.getId(), "LIVE")
            .stream().findFirst().orElse(null);

        if (current == null) return;

        AuctionLot lot = lotRepository.findLockedLot(room.getId(), current.getId()).orElse(null);
        if (lot == null || !"LIVE".equalsIgnoreCase(lot.getLotStatus())) return;

        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime deadline = lot.getNominatedAt().plusSeconds(room.getBidTimerSeconds());

        if (!now.isBefore(deadline)) return;

        Player player = playerRepository.findById(lot.getPlayerId()).orElse(null);
        if (player == null) return;

        BigDecimal nextBid = lot.getCurrentBid() == null
            ? lot.getOpeningPrice()
            : lot.getCurrentBid().add(incrementFor(lot.getCurrentBid()));

        List<RoomFranchise> teams = teamRepository.findByRoomId(room.getId());
        List<AiCandidate> candidates = new ArrayList<>();

        for (RoomFranchise team : teams) {
            if (Boolean.TRUE.equals(team.getHumanControlled())
                && !Boolean.TRUE.equals(team.getManagerSubmitted())) continue;
            if (Objects.equals(team.getId(), lot.getLeadingRoomFranchiseId())) continue;
            if (!hasCapacity(room, team, player, nextBid)) continue;

            Franchise franchise = franchiseRepository.findById(team.getFranchiseId())
                .orElse(null);
            if (franchise == null) continue;

            AiFranchisePriorityTarget target = targetRepository
                .findByFranchiseIdAndPlayerIdAndActiveTrue(
                    team.getFranchiseId(), player.getId()
                ).orElse(null);

            BigDecimal maximum = maximumWillingness(
                room, team, franchise.getShortName(), player, target,
                Objects.equals(lot.getLeadingRoomFranchiseId(), null)
                    ? false
                    : teams.stream().anyMatch(t ->
                        Objects.equals(t.getId(), lot.getLeadingRoomFranchiseId())
                            && Boolean.TRUE.equals(t.getHumanControlled()))
            );

            if (nextBid.compareTo(maximum) > 0) continue;

            long delayMillis = responseDelay(lot.getId(), team.getId());

            List<AuctionBid> lotBids =
                bidRepository.findByLotIdOrderByCreatedAtAsc(lot.getId());

            OffsetDateTime aiStartTime = lotBids.isEmpty()
                ? lot.getNominatedAt()
                : lotBids.get(0).getCreatedAt();

            long elapsedMillis = Math.max(
                0, Duration.between(aiStartTime, now).toMillis()
            );

            if (elapsedMillis < delayMillis) continue;

            double score = strategicScore(
                room, team, player, target, franchise.getShortName()
            );

            candidates.add(new AiCandidate(team.getId(), score));
        }

        if (candidates.isEmpty()) return;

        candidates.sort(Comparator.comparingDouble(AiCandidate::score).reversed());

        AiCandidate selected = candidates.get(0);

        // Recheck the lot and team under database locks before recording the bid.
        RoomFranchise team = teamRepository
            .findLockedByRoomAndId(room.getId(), selected.teamId())
            .orElse(null);

        if (team == null || (Boolean.TRUE.equals(team.getHumanControlled())
            && !Boolean.TRUE.equals(team.getManagerSubmitted()))) return;
        if (Objects.equals(team.getId(), lot.getLeadingRoomFranchiseId())) return;
        if (!hasCapacity(room, team, player, nextBid)) return;

        AuctionBid bid = new AuctionBid();
        bid.setRoomId(room.getId());
        bid.setLotId(lot.getId());
        bid.setRoomFranchiseId(team.getId());
        bid.setRoomManagerId(null);
        bid.setBidAmount(nextBid);
        bid.setBidType("AI");
        bidRepository.save(bid);

        lot.setCurrentBid(nextBid);
        lot.setLeadingRoomFranchiseId(team.getId());
        lot.setNominatedAt(now);
        lotRepository.save(lot);
    }

    private boolean hasCapacity(
        AuctionRoom room,
        RoomFranchise team,
        Player player,
        BigDecimal bid
    ) {
        int squadCount = valueOrZero(team.getSquadCount());
        int overseasCount = valueOrZero(team.getOverseasCount());

        if (squadCount >= room.getMaxSquadSize()) return false;

        boolean candidateOverseas = "OVERSEAS".equalsIgnoreCase(player.getInternationalStatus());
        if (candidateOverseas && overseasCount >= room.getMaxOverseasSquad()) return false;

        int remainingSlots = Math.max(0, room.getMinSquadSize() - squadCount - 1);
        if (remainingSlots == 0) {
            return team.getRemainingPurse().compareTo(bid) >= 0;
        }

        int overseasSlotsLeft = room.getMaxOverseasSquad() - overseasCount - (candidateOverseas ? 1 : 0);
        if (overseasSlotsLeft < 0) return false;

        java.util.Map<String, Integer> desiredRoles = java.util.Map.of(
            "BATTER", 6, "ALL_ROUNDER", 4, "WICKETKEEPER", 2, "BOWLER", 6
        );
        java.util.Map<String, Integer> currentRoles = new java.util.HashMap<>();

        java.util.List<RoomSquadPlayer> squad =
            squadRepository.findByRoomIdAndRoomFranchiseId(room.getId(), team.getId());

        for (RoomSquadPlayer squadPlayer : squad) {
            Player existing = playerRepository.findById(squadPlayer.getPlayerId()).orElse(null);
            if (existing != null && existing.getPrimaryRole() != null) {
                currentRoles.merge(existing.getPrimaryRole().toUpperCase(), 1, Integer::sum);
            }
        }
        if (player.getPrimaryRole() != null) {
            currentRoles.merge(player.getPrimaryRole().toUpperCase(), 1, Integer::sum);
        }

        java.util.Map<Long, Player> availableById = new java.util.LinkedHashMap<>();
        for (AuctionLot lot : lotRepository.findByRoomIdAndLotStatusOrderByLotNumberAsc(room.getId(), "PENDING")) {
            playerRepository.findById(lot.getPlayerId()).ifPresent(p ->
                availableById.putIfAbsent(p.getId(), p)
            );
        }
        for (AuctionLot lot : lotRepository.findByRoomIdAndLotStatusOrderByLotNumberAsc(room.getId(), "UNSOLD")) {
            playerRepository.findById(lot.getPlayerId()).ifPresent(p ->
                availableById.putIfAbsent(p.getId(), p)
            );
        }

        java.util.Set<Long> excludedIds = new java.util.HashSet<>();
        for (RoomSquadPlayer squadPlayer : squad) excludedIds.add(squadPlayer.getPlayerId());
        excludedIds.add(player.getId());

        java.util.List<Player> pool = availableById.values().stream()
            .filter(p -> !excludedIds.contains(p.getId()))
            .filter(p -> p.getBasePrice() != null)
            .toList();

        java.util.Set<Long> reservedIds = new java.util.HashSet<>();
        BigDecimal reserve = BigDecimal.ZERO;
        int roleSlots = 0;

        java.util.Comparator<Player> reserveOrder =
            java.util.Comparator
                .comparing((Player p) -> "OVERSEAS".equalsIgnoreCase(p.getInternationalStatus()))
                .thenComparing(Player::getBasePrice);

        for (java.util.Map.Entry<String, Integer> role : desiredRoles.entrySet()) {
            int needed = Math.max(0, role.getValue() - currentRoles.getOrDefault(role.getKey(), 0));
            roleSlots += needed;

            java.util.List<Player> candidates = pool.stream()
                .filter(p -> role.getKey().equalsIgnoreCase(p.getPrimaryRole()))
                .filter(p -> !reservedIds.contains(p.getId()))
                .sorted(reserveOrder)
                .toList();

            for (Player option : candidates) {
                if (needed == 0) break;
                boolean overseas = "OVERSEAS".equalsIgnoreCase(option.getInternationalStatus());
                if (overseas && overseasSlotsLeft == 0) continue;

                reservedIds.add(option.getId());
                reserve = reserve.add(option.getBasePrice());
                if (overseas) overseasSlotsLeft--;
                needed--;
            }
            if (needed > 0) return false;
        }

        int flexibleSlots = Math.max(0, remainingSlots - roleSlots);
        java.util.List<Player> flexibleCandidates = pool.stream()
            .filter(p -> !reservedIds.contains(p.getId()))
            .sorted(reserveOrder)
            .toList();

        for (Player option : flexibleCandidates) {
            if (flexibleSlots == 0) break;
            boolean overseas = "OVERSEAS".equalsIgnoreCase(option.getInternationalStatus());
            if (overseas && overseasSlotsLeft == 0) continue;

            reservedIds.add(option.getId());
            reserve = reserve.add(option.getBasePrice());
            if (overseas) overseasSlotsLeft--;
            flexibleSlots--;
        }

        if (flexibleSlots > 0) return false;

        return team.getRemainingPurse().subtract(reserve).compareTo(bid) >= 0;
    }

    private BigDecimal maximumWillingness(
        AuctionRoom room,
        RoomFranchise team,
        String franchise,
        Player player,
        AiFranchisePriorityTarget target,
        boolean humanIsLeading
    ) {
        BigDecimal base = player.getBasePrice();
        double multiplier = baseMultiplier(player, franchise);

        if (humanIsLeading) multiplier += 0.20;

        int roleGap = roleGap(room, team, player.getPrimaryRole());
        if (roleGap > 0) multiplier += Math.min(0.45, roleGap * 0.10);

        BigDecimal strategicLimit = base.multiply(BigDecimal.valueOf(multiplier));

        if (target != null && target.getMinimumTargetPrice() != null) {
            BigDecimal targetPrice = target.getMinimumTargetPrice();

            // The AI will pursue its own priority player up to the saved target price.
            if (strategicLimit.compareTo(targetPrice) < 0) {
                strategicLimit = targetPrice;
            }
        }

        return strategicLimit;
    }

    private double baseMultiplier(Player player, String franchise) {
        double multiplier;

        if (Boolean.TRUE.equals(player.getIsMarquee())) {
            multiplier = 2.8;
        } else if ("CAPPED".equalsIgnoreCase(player.getPlayerCategory())) {
            multiplier = 2.1;
        } else {
            multiplier = 1.6;
        }

        // Distinct, predictable franchise bidding personalities.
        if (Set.of("MI", "RCB", "PBKS").contains(franchise)) multiplier += 0.25;
        if (Set.of("CSK", "GT").contains(franchise)) multiplier += 0.05;
        if (Set.of("KKR", "LSG").contains(franchise)) multiplier -= 0.10;

        return multiplier;
    }

    private int roleGap(AuctionRoom room, RoomFranchise team, String role) {
        int desired;

        if ("BATTER".equalsIgnoreCase(role)) desired = 6;
        else if ("ALL_ROUNDER".equalsIgnoreCase(role)) desired = 4;
        else if ("WICKETKEEPER".equalsIgnoreCase(role)) desired = 2;
        else if ("BOWLER".equalsIgnoreCase(role)) desired = 6;
        else return 0;

        int current = 0;

        for (RoomSquadPlayer squadPlayer :
            squadRepository.findByRoomIdAndRoomFranchiseId(room.getId(), team.getId())) {
            Player existing = playerRepository.findById(squadPlayer.getPlayerId()).orElse(null);
            if (existing != null && role.equalsIgnoreCase(existing.getPrimaryRole())) {
                current++;
            }
        }

        return Math.max(0, desired - current);
    }

    private double strategicScore(
        AuctionRoom room,
        RoomFranchise team,
        Player player,
        AiFranchisePriorityTarget target,
        String franchise
    ) {
        double score = 0;

        if (target != null) score += 1000;

        score += roleGap(room, team, player.getPrimaryRole()) * 10;
        score += baseMultiplier(player, franchise);

        BigDecimal purse = team.getRemainingPurse();
        if (purse != null && team.getPurse() != null && team.getPurse().signum() > 0) {
            score += purse.divide(team.getPurse(), 4, java.math.RoundingMode.HALF_UP)
                .doubleValue() * 5;
        }

        return score;
    }

    private long responseDelay(Long lotId, Long teamId) {
        long variation = Math.floorMod(lotId * 31L + teamId * 17L, 651L);
        return 350L + variation;
    }

    private BigDecimal incrementFor(BigDecimal current) {
        if (current.compareTo(new BigDecimal("1.00")) < 0) return FIVE_LAKH;
        if (current.compareTo(new BigDecimal("2.00")) < 0) return TEN_LAKH;
        if (current.compareTo(new BigDecimal("5.00")) < 0) return TWENTY_LAKH;
        return TWENTY_FIVE_LAKH;
    }

    private int valueOrZero(Integer value) {
        return value == null ? 0 : value;
    }

    private record AiCandidate(Long teamId, double score) {}
}
