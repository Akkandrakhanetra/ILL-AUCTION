package com.illauction.controller;

import com.illauction.dto.AuctionActionRequest;
import com.illauction.dto.AuctionSetSelectionRequest;
import com.illauction.service.LiveAuctionService;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/auction/rooms")
@CrossOrigin(origins = "http://localhost:5173")
public class LiveAuctionController {
    private final LiveAuctionService service;

    public LiveAuctionController(LiveAuctionService service) {
        this.service = service;
    }

    @PostMapping("/{roomCode}/start")
    public Map<String, Object> start(
        @PathVariable String roomCode,
        @RequestBody AuctionActionRequest request
    ) {
        return service.startAuction(roomCode, request.managerKey());
    }

    @PostMapping("/{roomCode}/lots/{lotId}/bid")
    public Map<String, Object> bid(
        @PathVariable String roomCode,
        @PathVariable Long lotId,
        @RequestBody AuctionActionRequest request
    ) {
        return service.placeBid(roomCode, lotId, request);
    }

    @PostMapping("/{roomCode}/sets/select")
    public Map<String, Object> selectSet(
        @PathVariable String roomCode,
        @RequestBody AuctionSetSelectionRequest request
    ) {
        return service.selectSet(roomCode, request);
    }


    @PostMapping("/{roomCode}/submit-squad")
    public Map<String, Object> submitSquad(
        @PathVariable String roomCode,
        @RequestBody AuctionActionRequest request
    ) {
        return service.submitSquad(roomCode, request.managerKey());
    }

    @PostMapping("/{roomCode}/simulate-all")
    public Map<String, Object> simulateAll(
        @PathVariable String roomCode,
        @RequestBody AuctionActionRequest request
    ) {
        return service.simulateAll(roomCode, request.managerKey());
    }

    @PostMapping("/{roomCode}/pause")
    public Map<String, Object> pause(
        @PathVariable String roomCode,
        @RequestBody AuctionActionRequest request
    ) {
        return service.pauseAuction(roomCode, request.managerKey());
    }

    @PostMapping("/{roomCode}/resume")
    public Map<String, Object> resume(
        @PathVariable String roomCode,
        @RequestBody AuctionActionRequest request
    ) {
        return service.resumeAuction(roomCode, request.managerKey());
    }

    @PostMapping("/{roomCode}/lots/{lotId}/skip")
    public Map<String, Object> skip(
        @PathVariable String roomCode,
        @PathVariable Long lotId,
        @RequestBody AuctionActionRequest request
    ) {
        return service.skipPlayer(roomCode, lotId, request.managerKey());
    }

    @PostMapping("/{roomCode}/next-player")
    public Map<String, Object> nextPlayer(
        @PathVariable String roomCode,
        @RequestBody AuctionActionRequest request
    ) {
        return service.advanceToNextPlayer(roomCode, request.managerKey());
    }

    @GetMapping("/{roomCode}/live")
    public Map<String, Object> live(@PathVariable String roomCode) {
        return service.liveState(roomCode);
    }
}
