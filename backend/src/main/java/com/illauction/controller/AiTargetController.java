package com.illauction.controller;

import com.illauction.service.AiTargetImportService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.Map;

@RestController
@RequestMapping("/api/auction/rooms")
@CrossOrigin(origins = "http://localhost:5173")
public class AiTargetController {
    private final AiTargetImportService service;

    public AiTargetController(AiTargetImportService service) {
        this.service = service;
    }

    @PostMapping(value = "/{roomCode}/ai-targets/import",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> importTargets(
        @PathVariable String roomCode,
        @RequestParam("managerKey") String managerKey,
        @RequestParam("file") MultipartFile file
    ) {
        return service.importTargets(roomCode, managerKey, file);
    }
}
