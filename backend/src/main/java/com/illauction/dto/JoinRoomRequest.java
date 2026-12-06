package com.illauction.dto;

public record JoinRoomRequest(
    String displayName,
    String franchiseShortName,
    String managerRole
) {}
