package com.illauction.service;

import com.illauction.dto.CreateRoomRequest;
import com.illauction.dto.JoinRoomRequest;
import com.illauction.entity.*;
import com.illauction.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.*;

@Service
public class AuctionRoomService {
    private final AuctionRoomRepository roomRepository;
    private final RoomFranchiseRepository roomFranchiseRepository;
    private final RoomManagerRepository roomManagerRepository;
    private final FranchiseRepository franchiseRepository;
    private final SecureRandom random = new SecureRandom();

    private static final List<String> FRANCHISE_ORDER = List.of(
        "MI", "CSK", "RCB", "KKR", "RR",
        "SRH", "DC", "PBKS", "GT", "LSG"
    );

    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    public AuctionRoomService(
        AuctionRoomRepository roomRepository,
        RoomFranchiseRepository roomFranchiseRepository,
        RoomManagerRepository roomManagerRepository,
        FranchiseRepository franchiseRepository
    ) {
        this.roomRepository = roomRepository;
        this.roomFranchiseRepository = roomFranchiseRepository;
        this.roomManagerRepository = roomManagerRepository;
        this.franchiseRepository = franchiseRepository;
    }

    @Transactional
    public Map<String, Object> createRoom(CreateRoomRequest request) {
        int humanLimit = request.humanManagerLimit() == null
            ? 1 : request.humanManagerLimit();

        if (humanLimit < 1 || humanLimit > 9) {
            throw new IllegalArgumentException("Human manager limit must be between 1 and 9");
        }

        String mode = request.auctionMode() == null || request.auctionMode().isBlank()
            ? "QUICK" : request.auctionMode().trim().toUpperCase(Locale.ROOT);

        if (!mode.equals("QUICK") && !mode.equals("PRIVATE")) {
            throw new IllegalArgumentException("Auction mode must be QUICK or PRIVATE");
        }

        List<Franchise> franchises = new ArrayList<>(franchiseRepository.findAll());
        if (franchises.size() != 10) {
            throw new IllegalStateException("Exactly 10 initialized franchises are required");
        }

        franchises.sort(Comparator.comparingInt(
            f -> FRANCHISE_ORDER.indexOf(f.getShortName())
        ));

        for (int i = 0; i < FRANCHISE_ORDER.size(); i++) {
            if (!FRANCHISE_ORDER.get(i).equals(franchises.get(i).getShortName())) {
                throw new IllegalStateException("Franchise records do not match the expected ten franchises");
            }
        }

        AuctionRoom room = new AuctionRoom();
        room.setRoomCode(generateRoomCode());
        room.setRoomName(request.roomName() == null ? null : request.roomName().trim());
        room.setAuctionMode(mode);
        room.setHumanManagerLimit(humanLimit);
        room.setStartingPurse(new BigDecimal("120.00"));
        room.setBidTimerSeconds(15);
        room.setMinSquadSize(18);
        room.setMaxSquadSize(18);
        room.setMaxOverseasSquad(8);
        room.setMaxOverseasPlayingXi(4);
        room.setMaxRtmCards(2);
        room.setStatus("WAITING");
        room = roomRepository.save(room);

        List<RoomFranchise> roomFranchises = new ArrayList<>();
        for (Franchise franchise : franchises) {
            RoomFranchise rf = new RoomFranchise();
            rf.setRoomId(room.getId());
            rf.setFranchiseId(franchise.getId());
            rf.setHumanControlled(false);
            rf.setPurse(new BigDecimal("120.00"));
            rf.setRemainingPurse(new BigDecimal("120.00"));
            rf.setTotalRtmCards(2);
            rf.setRemainingRtmCards(2);
            rf.setSquadCount(0);
            rf.setOverseasCount(0);
            roomFranchises.add(rf);
        }
        roomFranchiseRepository.saveAll(roomFranchises);

        return roomSummary(room);
    }

    @Transactional
    public Map<String, Object> joinRoom(String roomCode, JoinRoomRequest request) {
        AuctionRoom room = getRoom(roomCode);

        if (!"WAITING".equals(room.getStatus())) {
            throw new IllegalArgumentException("This room is no longer accepting managers");
        }

        String managerKey = generateManagerKey();
        String displayName = required(request.displayName(), "Display name");
        String shortName = required(request.franchiseShortName(), "Franchise");
        String role = request.managerRole() == null || request.managerRole().isBlank()
            ? "MANAGER" : request.managerRole().trim().toUpperCase(Locale.ROOT);

        if (!role.equals("MANAGER") && !role.equals("CO_MANAGER")) {
            throw new IllegalArgumentException("Manager role must be MANAGER or CO_MANAGER");
        }

        if (roomManagerRepository.findByRoomIdAndManagerKey(room.getId(), managerKey).isPresent()) {
            throw new IllegalArgumentException("This manager key has already joined the room");
        }

        Franchise franchise = franchiseRepository.findByShortName(shortName)
            .orElseThrow(() -> new IllegalArgumentException("Franchise not found"));

        RoomFranchise rf = roomFranchiseRepository
            .findByRoomIdAndFranchiseId(room.getId(), franchise.getId())
            .orElseThrow(() -> new IllegalArgumentException("Franchise is not part of this room"));

        if (role.equals("MANAGER")) {
            if (Boolean.TRUE.equals(rf.getHumanControlled())) {
                throw new IllegalStateException("This franchise already has a manager");
            }

            long humanFranchises =
                roomFranchiseRepository.countByRoomIdAndHumanControlledTrue(room.getId());

            if (humanFranchises >= room.getHumanManagerLimit()) {
                throw new IllegalStateException("This room has reached its human manager limit");
            }

            rf.setHumanControlled(true);
            roomFranchiseRepository.save(rf);
        } else {
            if (!Boolean.TRUE.equals(rf.getHumanControlled()) ||
                !roomManagerRepository.existsByRoomIdAndRoomFranchiseIdAndManagerRole(
                    room.getId(), rf.getId(), "MANAGER")) {
                throw new IllegalArgumentException("A co-manager can join only after the franchise manager");
            }

            if (roomManagerRepository.existsByRoomIdAndRoomFranchiseIdAndManagerRole(
                room.getId(), rf.getId(), "CO_MANAGER")) {
                throw new IllegalStateException("This franchise already has a co-manager");
            }
        }

        RoomManager manager = new RoomManager();
        manager.setRoomId(room.getId());
        manager.setRoomFranchiseId(rf.getId());
        manager.setManagerKey(managerKey);
        manager.setDisplayName(displayName);
        manager.setManagerRole(role);
        manager.setConnected(true);
        manager.setLastSeenAt(OffsetDateTime.now());
        manager = roomManagerRepository.save(manager);

        return Map.of(
            "roomCode", room.getRoomCode(),
            "managerId", manager.getId(),
            "managerKey", manager.getManagerKey(),
            "displayName", manager.getDisplayName(),
            "managerRole", manager.getManagerRole(),
            "franchise", franchise.getShortName(),
            "message", "Successfully joined the auction room"
        );
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getRoomDetails(String roomCode) {
        AuctionRoom room = getRoom(roomCode);
        List<Map<String, Object>> teams = roomFranchiseRepository.findByRoomId(room.getId())
            .stream().map(rf -> {
                Franchise franchise = franchiseRepository.findById(rf.getFranchiseId())
                    .orElseThrow(() -> new IllegalStateException("Franchise record missing"));
                return Map.<String, Object>of(
                    "franchise", franchise.getShortName(),
                    "name", franchise.getName(),
                    "humanControlled", rf.getHumanControlled(),
                    "remainingPurse", rf.getRemainingPurse(),
                    "squadCount", rf.getSquadCount()
                );
            }).toList();

        List<Map<String, Object>> managers = roomManagerRepository.findByRoomId(room.getId())
            .stream().map(m -> Map.<String, Object>of(
                "managerId", m.getId(),
                "displayName", m.getDisplayName(),
                "managerRole", m.getManagerRole(),
                "roomFranchiseId", m.getRoomFranchiseId(),
                "connected", m.getConnected()
            )).toList();

        Map<String, Object> result = new LinkedHashMap<>(roomSummary(room));
        result.put("franchises", teams);
        result.put("managers", managers);
        return result;
    }

    private AuctionRoom getRoom(String code) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Room code is required");
        }
        return roomRepository.findByRoomCodeIgnoreCase(code.trim())
            .orElseThrow(() -> new IllegalArgumentException("Auction room not found"));
    }

    private String required(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value.trim();
    }

    private String generateManagerKey() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private String generateRoomCode() {
        for (int attempt = 0; attempt < 20; attempt++) {
            StringBuilder code = new StringBuilder("ILL");
            for (int i = 0; i < 6; i++) {
                code.append(CODE_CHARS.charAt(random.nextInt(CODE_CHARS.length())));
            }
            if (!roomRepository.existsByRoomCodeIgnoreCase(code.toString())) {
                return code.toString();
            }
        }
        throw new IllegalStateException("Could not generate a unique room code");
    }

    private Map<String, Object> roomSummary(AuctionRoom room) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("roomId", room.getId());
        result.put("roomCode", room.getRoomCode());
        result.put("roomName", room.getRoomName());
        result.put("auctionMode", room.getAuctionMode());
        result.put("status", room.getStatus());
        result.put("startingPurse", room.getStartingPurse());
        result.put("bidTimerSeconds", room.getBidTimerSeconds());
        result.put("minSquadSize", room.getMinSquadSize());
        result.put("maxSquadSize", room.getMaxSquadSize());
        result.put("maxOverseasSquad", room.getMaxOverseasSquad());
        result.put("maxOverseasPlayingXi", room.getMaxOverseasPlayingXi());
        result.put("maxRtmCards", room.getMaxRtmCards());
        result.put("humanManagerLimit", room.getHumanManagerLimit());
        return result;
    }
}
