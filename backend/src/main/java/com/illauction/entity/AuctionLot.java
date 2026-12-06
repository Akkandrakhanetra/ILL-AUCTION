package com.illauction.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "auction_lots",
    uniqueConstraints = {
        @UniqueConstraint(name = "uq_room_lot_number", columnNames = {"room_id", "lot_number"}),
        @UniqueConstraint(name = "uq_room_player_round", columnNames = {"room_id", "player_id", "auction_round"})
    })
@Getter
@Setter
public class AuctionLot {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_id", nullable = false)
    private Long roomId;

    @Column(name = "player_id", nullable = false)
    private Long playerId;

    @Column(name = "lot_number", nullable = false)
    private Integer lotNumber;

    @Column(name = "auction_round", nullable = false)
    private String auctionRound;

    private String category;

    @Column(name = "set_number")
    private Integer setNumber;

    @Column(name = "lot_status", nullable = false)
    private String lotStatus = "PENDING";

    @Column(name = "opening_price")
    private BigDecimal openingPrice;

    @Column(name = "current_bid")
    private BigDecimal currentBid;

    @Column(name = "leading_room_franchise_id")
    private Long leadingRoomFranchiseId;

    @Column(name = "nominated_at")
    private OffsetDateTime nominatedAt;

    @Column(name = "closed_at")
    private OffsetDateTime closedAt;
}
