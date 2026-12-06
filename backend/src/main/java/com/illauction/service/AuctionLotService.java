package com.illauction.service;

import com.illauction.entity.*;
import com.illauction.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class AuctionLotService {
    private static final List<String> CATEGORY_ORDER = List.of(
        "BATTERS", "ALL_ROUNDERS", "WICKETKEEPERS", "FAST_BOWLERS", "SPINNERS"
    );
    private static final int SET_SIZE = 10;

    private final AuctionRoomRepository roomRepository;
    private final AuctionLotRepository lotRepository;
    private final PlayerRepository playerRepository;

    public AuctionLotService(AuctionRoomRepository roomRepository,
                             AuctionLotRepository lotRepository,
                             PlayerRepository playerRepository) {
        this.roomRepository = roomRepository;
        this.lotRepository = lotRepository;
        this.playerRepository = playerRepository;
    }

    @Transactional
    public Map<String, Object> generateLots(String roomCode) {
        AuctionRoom room = roomRepository.findByRoomCodeIgnoreCase(roomCode)
            .orElseThrow(() -> new IllegalArgumentException("Auction room not found."));

        if (!"WAITING".equalsIgnoreCase(room.getStatus())) {
            throw new IllegalStateException("Lots can only be generated before the auction starts.");
        }
        if (lotRepository.existsByRoomId(room.getId())) {
            throw new IllegalStateException("Auction lots already exist for this room.");
        }

        List<Player> players = playerRepository.findAll().stream()
            .filter(p -> Boolean.TRUE.equals(p.getActive()))
            .toList();

        if (players.isEmpty()) {
            throw new IllegalStateException("No active players are available.");
        }

        List<String> invalid = players.stream()
            .filter(p -> p.getBasePrice() == null || p.getBasePrice().signum() <= 0
                || p.getPlayerCategory() == null || p.getAuctionGroup() == null
                || p.getAuctionGroup().isBlank())
            .map(Player::getFullName)
            .toList();

        if (!invalid.isEmpty()) {
            throw new IllegalStateException("Some active players are missing auction data: "
                + String.join(", ", invalid));
        }

        List<AuctionLot> lots = new ArrayList<>();
        int lotNumber = 1;

        List<Player> marquee = players.stream()
            .filter(p -> Boolean.TRUE.equals(p.getIsMarquee()))
            .collect(Collectors.toCollection(ArrayList::new));
        lotNumber = addCategorySets(lots, room.getId(), marquee, lotNumber,
            "MARQUEE", "MARQUEE");

        for (String category : CATEGORY_ORDER) {
            List<Player> capped = players.stream()
                .filter(p -> !Boolean.TRUE.equals(p.getIsMarquee()))
                .filter(p -> "CAPPED".equalsIgnoreCase(p.getPlayerCategory()))
                .filter(p -> category.equalsIgnoreCase(p.getAuctionGroup()))
                .collect(Collectors.toCollection(ArrayList::new));
            lotNumber = addCategorySets(lots, room.getId(), capped, lotNumber, "CAPPED", category);

        }

        for (String category : CATEGORY_ORDER) {
            List<Player> uncapped = players.stream()
                .filter(p -> !Boolean.TRUE.equals(p.getIsMarquee()))
                .filter(p -> "UNCAPPED".equalsIgnoreCase(p.getPlayerCategory()))
                .filter(p -> category.equalsIgnoreCase(p.getAuctionGroup()))
                .collect(Collectors.toCollection(ArrayList::new));
            lotNumber = addCategorySets(lots, room.getId(), uncapped, lotNumber, "UNCAPPED", category);
        }

        Set<Long> included = lots.stream().map(AuctionLot::getPlayerId).collect(Collectors.toSet());
        List<String> omitted = players.stream()
            .filter(p -> !included.contains(p.getId()))
            .map(Player::getFullName)
            .toList();

        if (!omitted.isEmpty()) {
            throw new IllegalStateException("Some players have unsupported auction groups; no lots were created: "
                + String.join(", ", omitted));
        }

        lotRepository.saveAll(lots);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("roomCode", room.getRoomCode());
        result.put("totalLots", lots.size());
        result.put("marqueePlayers", marquee.size());
        result.put("setSize", SET_SIZE);
        result.put("status", "PENDING");
        result.put("message", "Auction lots generated. The auction has not started.");
        return result;
    }

    private int addCategorySets(List<AuctionLot> lots, Long roomId,
                                List<Player> players, int nextLot,
                                String round, String category) {
        players.sort(Comparator.comparing(Player::getId));
        int setNumber = 1;

        for (int start = 0; start < players.size(); start += SET_SIZE) {
            List<Player> set = new ArrayList<>(
                players.subList(start, Math.min(start + SET_SIZE, players.size()))
            );
            Collections.shuffle(set);
            nextLot = addSet(lots, roomId, set, nextLot, round, category, setNumber++);
        }
        return nextLot;
    }

    private int addSet(List<AuctionLot> lots, Long roomId, List<Player> players,
                       int nextLot, String round, String category, int setNumber) {
        for (Player player : players) {
            AuctionLot lot = new AuctionLot();
            lot.setRoomId(roomId);
            lot.setPlayerId(player.getId());
            lot.setLotNumber(nextLot++);
            lot.setAuctionRound(round);
            lot.setCategory(category);
            lot.setSetNumber(setNumber);
            lot.setLotStatus("PENDING");
            lot.setOpeningPrice(player.getBasePrice());
            lots.add(lot);
        }
        return nextLot;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getLots(String roomCode) {
        AuctionRoom room = roomRepository.findByRoomCodeIgnoreCase(roomCode)
            .orElseThrow(() -> new IllegalArgumentException("Auction room not found."));

        Map<Long, Player> players = playerRepository.findAll().stream()
            .collect(Collectors.toMap(Player::getId, p -> p));

        return lotRepository.findByRoomIdOrderByLotNumberAsc(room.getId()).stream()
            .map(lot -> {
                Player player = players.get(lot.getPlayerId());
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("lotId", lot.getId());
                row.put("lotNumber", lot.getLotNumber());
                row.put("playerId", lot.getPlayerId());
                row.put("playerName", player == null ? "Unknown" : player.getFullName());
                row.put("country", player == null ? null : player.getCountry());
                row.put("primaryRole", player == null ? null : player.getPrimaryRole());
                row.put("auctionRound", lot.getAuctionRound());
                row.put("category", lot.getCategory());
                row.put("setNumber", lot.getSetNumber());
                row.put("openingPrice", lot.getOpeningPrice());
                row.put("status", lot.getLotStatus());
                return row;
            })
            .toList();
    }
}
