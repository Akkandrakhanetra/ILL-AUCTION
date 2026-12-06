package com.illauction.service.enrichment;

import com.illauction.entity.Player;
import com.illauction.repository.PlayerRepository;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStreamReader;
import java.io.Reader;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class PlayerEnrichmentService {

    private final PlayerRepository playerRepository;

    private static final Set<String> ROLES = Set.of(
            "BATTER", "BOWLER", "ALL_ROUNDER", "WICKETKEEPER"
    );

    private static final Set<String> CATEGORIES = Set.of(
            "CAPPED", "UNCAPPED"
    );

    private static final Set<String> STATUSES = Set.of(
            "INDIAN", "OVERSEAS"
    );

    private static final Set<String> GROUPS = Set.of(
            "MARQUEE", "BATTERS", "ALL_ROUNDERS",
            "WICKETKEEPERS", "FAST_BOWLERS", "SPINNERS"
    );

    public PlayerEnrichmentService(PlayerRepository playerRepository) {
        this.playerRepository = playerRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> preview(MultipartFile file) throws IOException {
        return process(file, false);
    }

    @Transactional
    public Map<String, Object> apply(MultipartFile file) throws IOException {
        return process(file, true);
    }

    private Map<String, Object> process(
            MultipartFile file,
            boolean apply
    ) throws IOException {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Upload a non-empty CSV file.");
        }

        String filename = file.getOriginalFilename();

        if (filename == null || !filename.toLowerCase(Locale.ROOT).endsWith(".csv")) {
            throw new IllegalArgumentException("Only CSV files are supported.");
        }

        List<Map<String, String>> rows = readCsv(file);
        Set<String> seen = new HashSet<>();
        List<String> errors = new ArrayList<>();

        int matched = 0;
        int updated = 0;
        int skipped = 0;

        for (int i = 0; i < rows.size(); i++) {
            Map<String, String> row = rows.get(i);
            int rowNumber = i + 2;

            String name = value(row, "full_name");
            String country = value(row, "country");

            if (blank(name) || blank(country)) {
                errors.add("Row " + rowNumber + ": full_name and country are required.");
                skipped++;
                continue;
            }

            String key = name.toLowerCase(Locale.ROOT) + "|" +
                    country.toLowerCase(Locale.ROOT);

            if (!seen.add(key)) {
                errors.add("Row " + rowNumber + ": duplicate player in CSV: " + name);
                skipped++;
                continue;
            }

            Optional<Player> result =
                    playerRepository.findByFullNameIgnoreCaseAndCountryIgnoreCase(
                            name, country
                    );

            if (result.isEmpty()) {
                errors.add("Row " + rowNumber + ": player not found: " +
                        name + " (" + country + ")");
                skipped++;
                continue;
            }

            Player player = result.get();

            try {
                validate(row);
                matched++;

                if (apply) {
                    updatePlayer(player, row);
                    playerRepository.save(player);
                    updated++;
                }
            } catch (IllegalArgumentException exception) {
                errors.add("Row " + rowNumber + ": " + exception.getMessage());
                skipped++;
            }
        }

        if (apply && !errors.isEmpty()) {
            throw new IllegalArgumentException(
                    "No player records were changed because the CSV contains errors. Fix them and preview again."
            );
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("message", apply
                ? "Player enrichment completed."
                : "Preview completed. No player records were changed.");
        response.put("totalRows", rows.size());
        response.put("matchedValidRows", matched);
        response.put("updated", updated);
        response.put("skipped", skipped);
        response.put("errors", errors);

        return response;
    }

    private List<Map<String, String>> readCsv(MultipartFile file)
            throws IOException {

        List<Map<String, String>> rows = new ArrayList<>();

        try (Reader reader = new InputStreamReader(
                file.getInputStream(), StandardCharsets.UTF_8
        );
             CSVParser parser = CSVParser.parse(
                     reader,
                     CSVFormat.DEFAULT.builder()
                             .setHeader()
                             .setSkipHeaderRecord(true)
                             .setIgnoreEmptyLines(true)
                             .setTrim(true)
                             .build()
             )) {

            Set<String> headers = new HashSet<>();
            for (String header : parser.getHeaderMap().keySet()) {
                headers.add(normalize(header));
            }

            if (!headers.contains("full_name") || !headers.contains("country")) {
                throw new IllegalArgumentException(
                        "CSV must contain full_name and country columns."
                );
            }

            for (CSVRecord record : parser) {
                Map<String, String> row = new HashMap<>();

                for (String header : parser.getHeaderMap().keySet()) {
                    row.put(normalize(header), record.get(header).trim());
                }

                rows.add(row);
            }
        }

        return rows;
    }

    private void validate(Map<String, String> row) {

        checkSet(row, "primary_role", ROLES);
        checkSet(row, "player_category", CATEGORIES);
        checkSet(row, "international_status", STATUSES);
        checkSet(row, "auction_group", GROUPS);

        String price = value(row, "base_price");
        if (!blank(price)) {
            try {
                if (new BigDecimal(price.replace(",", "")).compareTo(BigDecimal.ZERO) <= 0) {
                    throw new IllegalArgumentException("base_price must be greater than zero.");
                }
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException("Invalid base_price: " + price);
            }
        }

        checkBoolean(row, "is_marquee");
        checkBoolean(row, "is_protected");
    }

    private void checkSet(
            Map<String, String> row,
            String field,
            Set<String> allowed
    ) {
        String value = value(row, field);

        if (blank(value)) {
            return;
        }

        String normalized = value.trim().toUpperCase(Locale.ROOT).replaceAll("[\\s-]+", "_");

        if (!allowed.contains(normalized)) {
            throw new IllegalArgumentException(
                    "Invalid " + field + ": " + value +
                    ". Allowed values: " + allowed
            );
        }
    }

    private void checkBoolean(Map<String, String> row, String field) {
        String value = value(row, field);

        if (blank(value)) {
            return;
        }

        if (!Set.of("TRUE", "FALSE", "YES", "NO", "1", "0", "T", "F")
                .contains(value.toUpperCase(Locale.ROOT))) {
            throw new IllegalArgumentException(
                    field + " must be TRUE/FALSE, YES/NO or 1/0."
            );
        }
    }

    private void updatePlayer(Player player, Map<String, String> row) {

        setText(row, "primary_role", player::setPrimaryRole);
        setText(row, "secondary_role", player::setSecondaryRole);
        setText(row, "batting_style", player::setBattingStyle);
        setText(row, "bowling_style", player::setBowlingStyle);
        setText(row, "player_category", player::setPlayerCategory);
        setText(row, "international_status", player::setInternationalStatus);
        setText(row, "auction_group", player::setAuctionGroup);

        String price = value(row, "base_price");
        if (!blank(price)) {
            player.setBasePrice(new BigDecimal(price.replace(",", "")));
        }

        String marquee = value(row, "is_marquee");
        if (!blank(marquee)) {
            player.setIsMarquee(parseBoolean(marquee));
        }

        String protectedPlayer = value(row, "is_protected");
        if (!blank(protectedPlayer)) {
            player.setIsProtected(parseBoolean(protectedPlayer));
        }
    }

    private void setText(
            Map<String, String> row,
            String field,
            java.util.function.Consumer<String> setter
    ) {
        String value = value(row, field);
        if (!blank(value)) {
            setter.accept(value.trim());
        }
    }

    private Boolean parseBoolean(String value) {
        return Set.of("TRUE", "YES", "1", "T")
                .contains(value.toUpperCase(Locale.ROOT));
    }

    private String value(Map<String, String> row, String field) {
        return row.get(field);
    }

    private String normalize(String value) {
        return value == null ? "" :
                value.trim().toLowerCase(Locale.ROOT)
                        .replaceAll("[\\s-]+", "_");
    }

    private boolean blank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
