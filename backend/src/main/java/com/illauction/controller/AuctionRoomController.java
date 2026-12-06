package com.illauction.controller;

import com.illauction.dto.CreateRoomRequest;
import com.illauction.dto.JoinRoomRequest;
import com.illauction.service.AuctionRoomService;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/auction/rooms")
@CrossOrigin(origins = "http://localhost:5173")
public class AuctionRoomController {
    private final AuctionRoomService auctionRoomService;

    public AuctionRoomController(AuctionRoomService auctionRoomService) {
        this.auctionRoomService = auctionRoomService;
    }

    @PostMapping
    public Map<String, Object> createRoom(@RequestBody CreateRoomRequest request) {
        return auctionRoomService.createRoom(request);
    }

    @PostMapping("/{roomCode}/join")
    public Map<String, Object> joinRoom(
        @PathVariable String roomCode,
        @RequestBody JoinRoomRequest request
    ) {
        return auctionRoomService.joinRoom(roomCode, request);
    }

    @GetMapping("/{roomCode}")
    public Map<String, Object> getRoom(@PathVariable String roomCode) {
        return auctionRoomService.getRoomDetails(roomCode);
    }
}
