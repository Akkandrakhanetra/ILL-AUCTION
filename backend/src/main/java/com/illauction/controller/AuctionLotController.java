package com.illauction.controller;

import com.illauction.service.AuctionLotService;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auction/rooms")
@CrossOrigin(origins = "http://localhost:5173")
public class AuctionLotController {
    private final AuctionLotService auctionLotService;

    public AuctionLotController(AuctionLotService auctionLotService) {
        this.auctionLotService = auctionLotService;
    }

    @PostMapping("/{roomCode}/lots/generate")
    public Map<String, Object> generateLots(@PathVariable String roomCode) {
        return auctionLotService.generateLots(roomCode);
    }

    @GetMapping("/{roomCode}/lots")
    public List<Map<String, Object>> getLots(@PathVariable String roomCode) {
        return auctionLotService.getLots(roomCode);
    }
}
