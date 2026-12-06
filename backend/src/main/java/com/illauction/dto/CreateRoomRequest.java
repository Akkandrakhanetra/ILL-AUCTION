package com.illauction.dto;

public record CreateRoomRequest(
    String roomName,
    String auctionMode,
    Integer humanManagerLimit
) {}
