
package com.illauction.controller;

import com.illauction.service.importer.PlayerImportService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/players")
@CrossOrigin(origins = "http://localhost:5173")
public class PlayerImportController {

    private final PlayerImportService playerImportService;

    public PlayerImportController(PlayerImportService playerImportService) {
        this.playerImportService = playerImportService;
    }

    @PostMapping("/import")
    public ResponseEntity<Map<String, Object>> importPlayers(
            @RequestParam("file") MultipartFile file
    ) throws IOException {

        Map<String, Object> result =
                playerImportService.importPlayers(file);

        return ResponseEntity.ok(result);
    }
}

