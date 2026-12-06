
package com.illauction.service.importer;

import com.illauction.entity.Player;
import com.illauction.repository.PlayerRepository;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import org.apache.poi.ss.usermodel.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class PlayerImportService {

    private final PlayerRepository playerRepository;

    public PlayerImportService(PlayerRepository playerRepository) {
        this.playerRepository = playerRepository;
    }

    @Transactional
    public Map<String, Object> importPlayers(MultipartFile file) throws IOException {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please upload a non-empty file.");
        }

        String filename = file.getOriginalFilename();

        if (filename == null) {
            throw new IllegalArgumentException("File name is missing.");
        }

        String extension = filename.substring(filename.lastIndexOf('.') + 1)
                .toLowerCase(Locale.ROOT);

        List<Map<String, String>> rows;

        if (extension.equals("csv")) {
            rows = readCsv(file);
        } else if (extension.equals("xlsx") || extension.equals("xls")) {
            rows = readExcel(file);
        } else {
            throw new IllegalArgumentException(
                    "Only CSV, XLS and XLSX files are supported."
            );
        }

        int imported = 0;
        int updated = 0;
        int skipped = 0;

        for (Map<String, String> row : rows) {

            Player player;

            try {
                player = mapToPlayer(row);
            } catch (RuntimeException exception) {
                skipped++;
                continue;
            }

            if (isBlank(player.getFullName()) || isBlank(player.getCountry())) {
                skipped++;
                continue;
            }

            Optional<Player> existing =
                    playerRepository.findByFullNameIgnoreCaseAndCountryIgnoreCase(
                            player.getFullName(),
                            player.getCountry()
                    );

            if (existing.isPresent()) {

                Player savedPlayer = existing.get();

                if (!isBlank(value(row, "photo_url"))) {
                    savedPlayer.setPhotoUrl(player.getPhotoUrl());
                }

                if (!isBlank(value(row, "primary_role"))) {
                    savedPlayer.setPrimaryRole(player.getPrimaryRole());
                }

                if (!isBlank(value(row, "secondary_role"))) {
                    savedPlayer.setSecondaryRole(player.getSecondaryRole());
                }

                if (!isBlank(value(row, "batting_style"))) {
                    savedPlayer.setBattingStyle(player.getBattingStyle());
                }

                if (!isBlank(value(row, "bowling_style"))) {
                    savedPlayer.setBowlingStyle(player.getBowlingStyle());
                }

                if (!isBlank(value(row, "player_category", "category"))) {
                    savedPlayer.setPlayerCategory(player.getPlayerCategory());
                }

                if (!isBlank(value(row, "base_price"))) {
                    savedPlayer.setBasePrice(player.getBasePrice());
                }

                if (!isBlank(value(row, "international_status"))) {
                    savedPlayer.setInternationalStatus(
                            player.getInternationalStatus()
                    );
                }

                if (!isBlank(value(row, "auction_number"))) {
                    savedPlayer.setAuctionNumber(player.getAuctionNumber());
                }

                if (!isBlank(value(row, "auction_group"))) {
                    savedPlayer.setAuctionGroup(player.getAuctionGroup());
                }

                if (!isBlank(value(row, "is_marquee"))) {
                    savedPlayer.setIsMarquee(player.getIsMarquee());
                }

                if (!isBlank(value(row, "is_protected"))) {
                    savedPlayer.setIsProtected(player.getIsProtected());
                }

                playerRepository.saveAndFlush(savedPlayer);
                updated++;

            } else {

                playerRepository.saveAndFlush(player);
                imported++;
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("message", "Player import completed.");
        result.put("totalRows", rows.size());
        result.put("imported", imported);
        result.put("updated", updated);
        result.put("skipped", skipped);

        return result;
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
                             .build()
             )) {

            for (CSVRecord record : parser) {

                Map<String, String> row = new HashMap<>();

                for (String header : parser.getHeaderMap().keySet()) {
                    row.put(
                            normalize(header),
                            record.get(header).trim()
                    );
                }

                rows.add(row);
            }
        }

        return rows;
    }

    private List<Map<String, String>> readExcel(MultipartFile file)
            throws IOException {

        List<Map<String, String>> rows = new ArrayList<>();

        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {

            Sheet sheet = workbook.getSheetAt(0);

            if (sheet.getPhysicalNumberOfRows() == 0) {
                return rows;
            }

            DataFormatter formatter = new DataFormatter();

            FormulaEvaluator evaluator =
                    workbook.getCreationHelper().createFormulaEvaluator();

            Row headerRow = sheet.getRow(0);

            if (headerRow == null) {
                return rows;
            }

            Map<Integer, String> headers = new HashMap<>();

            for (Cell cell : headerRow) {
                headers.put(
                        cell.getColumnIndex(),
                        normalize(formatter.formatCellValue(cell, evaluator))
                );
            }

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {

                Row excelRow = sheet.getRow(i);

                if (excelRow == null) {
                    continue;
                }

                Map<String, String> row = new HashMap<>();

                for (Map.Entry<Integer, String> header : headers.entrySet()) {

                    Cell cell = excelRow.getCell(
                            header.getKey(),
                            Row.MissingCellPolicy.RETURN_BLANK_AS_NULL
                    );

                    String value = cell == null
                            ? ""
                            : formatter.formatCellValue(cell, evaluator).trim();

                    row.put(header.getValue(), value);
                }

                rows.add(row);
            }
        }

        return rows;
    }

    private Player mapToPlayer(Map<String, String> row) {

        Player player = new Player();

        player.setFullName(value(row, "full_name", "name", "player_name"));
        player.setCountry(value(row, "country", "nationality"));
        player.setAge(integer(row, "age"));
        player.setPhotoUrl(value(row, "photo_url"));

        player.setPrimaryRole(value(row, "primary_role"));
        player.setSecondaryRole(value(row, "secondary_role"));
        player.setBattingStyle(value(row, "batting_style"));
        player.setBowlingStyle(value(row, "bowling_style"));

        player.setPlayerCategory(value(row, "player_category", "category"));
        player.setBasePrice(decimal(row, "base_price"));

        player.setInternationalStatus(
                value(row, "international_status")
        );

        player.setPlayedInIpl2026(bool(row, "played_in_ipl_2026"));
        player.setFirstIplSeason(integer(row, "first_ipl_season"));
        player.setLastIplSeason(integer(row, "last_ipl_season"));
        player.setOriginalFranchise(value(row, "original_franchise"));

        player.setAuctionNumber(integer(row, "auction_number"));
        player.setAuctionGroup(value(row, "auction_group"));

        player.setIsMarquee(bool(row, "is_marquee"));
        player.setIsProtected(bool(row, "is_protected"));

        player.setMatches(integer(row, "matches"));
        player.setRuns(integer(row, "runs"));
        player.setWickets(integer(row, "wickets"));

        player.setBattingAverage(decimal(row, "batting_average"));
        player.setStrikeRate(decimal(row, "strike_rate"));
        player.setEconomyRate(decimal(row, "economy_rate"));

        player.setActive(true);

        return player;
    }

    private String value(
            Map<String, String> row,
            String... possibleHeaders
    ) {
        for (String header : possibleHeaders) {

            String result = row.get(normalize(header));

            if (!isBlank(result)) {
                return result.trim();
            }
        }

        return null;
    }

    private Integer integer(Map<String, String> row, String header) {

        String value = value(row, header);

        if (isBlank(value)) {
            return null;
        }

        return Integer.valueOf(value.trim());
    }

    private BigDecimal decimal(Map<String, String> row, String header) {

        String value = value(row, header);

        if (isBlank(value)) {
            return null;
        }

        return new BigDecimal(value.trim().replace(",", ""));
    }

    private Boolean bool(Map<String, String> row, String header) {

        String value = value(row, header);

        if (isBlank(value)) {
            return false;
        }

        return value.equalsIgnoreCase("true")
                || value.equalsIgnoreCase("yes")
                || value.equals("1")
                || value.equalsIgnoreCase("y");
    }

    private String normalize(String value) {

        return value == null
                ? ""
                : value.trim()
                       .toLowerCase(Locale.ROOT)
                       .replaceAll("[\\s-]+", "_");
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
