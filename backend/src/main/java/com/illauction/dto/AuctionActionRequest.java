package com.illauction.dto;

import java.math.BigDecimal;

public record AuctionActionRequest(String managerKey, BigDecimal amount) {}
