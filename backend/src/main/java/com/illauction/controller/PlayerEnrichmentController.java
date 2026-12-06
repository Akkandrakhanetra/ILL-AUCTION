package com.illauction.controller;

import com.illauction.service.enrichment.PlayerEnrichmentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/players/enrich")
@CrossOrigin(origins = "http://localhost:5173")
public class PlayerEnrichmentController {

    private final PlayerEnrichmentService enrichmentService;

    public PlayerEnrichmentController(
            PlayerEnrichmentService enrichmentService
    ) {
        this.enrichmentService = enrichmentService;
    }

    @PostMapping("/preview")
    public ResponseEntity<Map<String, Object>> preview(
            @RequestParam("file") MultipartFile file
    ) throws IOException {
        return ResponseEntity.ok(enrichmentService.preview(file));
    }

    @PostMapping("/apply")
    public ResponseEntity<Map<String, Object>> apply(
            @RequestParam("file") MultipartFile file
    ) throws IOException {
        return ResponseEntity.ok(enrichmentService.apply(file));
    }
}
