package com.illauction.service;

import com.illauction.entity.*;
import com.illauction.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class AiTargetImportService {
    private final AuctionRoomRepository roomRepository;
    private final RoomManagerRepository managerRepository;
    private final RoomFranchiseRepository roomFranchiseRepository;
    private final FranchiseRepository franchiseRepository;
    private final PlayerRepository playerRepository;
    private final AiPriorityTargetRepository targetRepository;

    public AiTargetImportService(
        AuctionRoomRepository roomRepository,
        RoomManagerRepository managerRepository,
        RoomFranchiseRepository roomFranchiseRepository,
        FranchiseRepository franchiseRepository,
        PlayerRepository playerRepository,
        AiPriorityTargetRepository targetRepository
    ) {
        this.roomRepository = roomRepository;
        this.managerRepository = managerRepository;
        this.roomFranchiseRepository = roomFranchiseRepository;
        this.franchiseRepository = franchiseRepository;
        this.playerRepository = playerRepository;
        this.targetRepository = targetRepository;
    }

    private record Row(String franchise, String player, BigDecimal price,
                       Long roomFranchiseId, Long playerId) {}

    @Transactional
    public Map<String, Object> importTargets(
        String roomCode, String managerKey, MultipartFile file
    ) {
        AuctionRoom room = roomRepository.findLockedByRoomCode(roomCode)
            .orElseThrow(() -> new IllegalArgumentException("Auction room not found."));

        if (!"WAITING".equalsIgnoreCase(room.getStatus())) {
            throw new IllegalStateException("AI targets can only be imported before the auction starts.");
        }
        if (managerKey == null || managerKey.isBlank()) {
            throw new IllegalArgumentException("Manager key is required.");
        }

        RoomManager manager = managerRepository
            .findByRoomIdAndManagerKey(room.getId(), managerKey.trim())
            .orElseThrow(() -> new IllegalArgumentException("Invalid manager key."));

        if (!"MANAGER".equalsIgnoreCase(manager.getManagerRole())) {
            throw new IllegalStateException("Only the franchise manager can import AI targets.");
        }
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select the AI target CSV file.");
        }

        List<String[]> raw = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
            new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.isBlank()) raw.add(line.replace("\uFEFF", "").split(",", -1));
            }
        } catch (Exception e) {
            throw new IllegalArgumentException("Could not read the CSV file.");
        }

        if (raw.size() < 2 ||
            !String.join(",", raw.get(0)).equalsIgnoreCase(
                "franchiseShortName,playerName,targetPrice")) {
            throw new IllegalArgumentException(
                "CSV header must be franchiseShortName,playerName,targetPrice."
            );
        }

        Map<String, RoomFranchise> teams = new HashMap<>();
        for (RoomFranchise team : roomFranchiseRepository.findByRoomId(room.getId())) {
            Franchise franchise = franchiseRepository.findById(team.getFranchiseId())
                .orElseThrow(() -> new IllegalStateException("Franchise record missing."));
            teams.put(franchise.getShortName().toUpperCase(Locale.ROOT), team);
        }

        Set<String> seen = new HashSet<>();
        List<Row> validated = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        for (int i = 1; i < raw.size(); i++) {
            String[] cols = raw.get(i);
            if (cols.length != 3) {
                errors.add("Row " + (i + 1) + ": expected 3 columns.");
                continue;
            }

            String shortName = cols[0].trim().toUpperCase(Locale.ROOT);
            String playerName = cols[1].trim();
            String key = shortName + "|" + playerName.toLowerCase(Locale.ROOT);

            if (playerName.isBlank() || !seen.add(key)) {
                errors.add("Row " + (i + 1) + ": blank or duplicate player entry.");
                continue;
            }

            try {
                BigDecimal price = new BigDecimal(cols[2].trim());
                if (price.compareTo(BigDecimal.ZERO) <= 0) {
                    errors.add("Row " + (i + 1) + ": target price must be positive.");
                    continue;
                }

                RoomFranchise team = teams.get(shortName);
                if (team == null) {
                    errors.add("Row " + (i + 1) + ": unknown franchise " + shortName + ".");
                    continue;
                }

                Player player = playerRepository.findByFullNameIgnoreCase(playerName)
                    .orElse(null);
                if (player == null) {
                    errors.add("Row " + (i + 1) + ": player not found: " + playerName + ".");
                    continue;
                }

                validated.add(new Row(shortName, playerName, price, team.getId(), player.getId()));
            } catch (NumberFormatException e) {
                errors.add("Row " + (i + 1) + ": invalid target price.");
            }
        }

        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(
                "No targets were imported. CSV validation errors: " + String.join(" ", errors)
            );
        }

        Map<String, AiPriorityTarget> existing = new HashMap<>();
        for (AiPriorityTarget target : targetRepository.findByRoomId(room.getId())) {
            existing.put(target.getRoomFranchiseId() + "|" + target.getPlayerId(), target);
        }

        int inserted = 0;
        int updated = 0;
        BigDecimal total = BigDecimal.ZERO;

        for (Row row : validated) {
            String targetKey = row.roomFranchiseId() + "|" + row.playerId();
            AiPriorityTarget target = existing.get(targetKey);

            if (target == null) {
                target = new AiPriorityTarget();
                target.setRoomId(room.getId());
                target.setRoomFranchiseId(row.roomFranchiseId());
                target.setPlayerId(row.playerId());
                inserted++;
            } else {
                updated++;
            }

            target.setMinimumTargetPrice(row.price());
            target.setActive(true);
            targetRepository.save(target);
            total = total.add(row.price());
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("roomCode", room.getRoomCode());
        result.put("validatedRows", validated.size());
        result.put("inserted", inserted);
        result.put("updated", updated);
        result.put("totalTargetValue", total);
        result.put("message", "AI priority targets imported successfully.");
        return result;
    }
}
