package com.illauction.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "auction_rooms")
@Getter
@Setter
public class AuctionRoom {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_code", nullable = false, unique = true)
    private String roomCode;

    @Column(name = "room_name")
    private String roomName;

    @Column(name = "auction_mode", nullable = false)
    private String auctionMode = "QUICK";

    @Column(nullable = false)
    private String status = "WAITING";

    @Column(name = "starting_purse", nullable = false)
    private BigDecimal startingPurse = new BigDecimal("120.00");

    @Column(name = "bid_timer_seconds", nullable = false)
    private Integer bidTimerSeconds = 15;

    @Column(name = "min_squad_size", nullable = false)
    private Integer minSquadSize = 18;

    @Column(name = "max_squad_size", nullable = false)
    private Integer maxSquadSize = 18;

    @Column(name = "max_overseas_squad", nullable = false)
    private Integer maxOverseasSquad = 8;

    @Column(name = "max_overseas_playing_xi", nullable = false)
    private Integer maxOverseasPlayingXi = 4;

    @Column(name = "max_rtm_cards", nullable = false)
    private Integer maxRtmCards = 2;

    @Column(name = "human_manager_limit", nullable = false)
    private Integer humanManagerLimit = 9;

    @Column(name = "paused_remaining_seconds")
    private Integer pausedRemainingSeconds;

    @Column(name = "auto_simulate", nullable = false)
    private Boolean autoSimulate = false;

    @Column(name = "next_lot_at")
    private OffsetDateTime nextLotAt;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = OffsetDateTime.now();
    }
}
