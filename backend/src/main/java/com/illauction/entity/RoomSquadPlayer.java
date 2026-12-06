package com.illauction.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "room_squad_players")
@Getter
@Setter
public class RoomSquadPlayer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_id", nullable = false)
    private Long roomId;

    @Column(name = "room_franchise_id", nullable = false)
    private Long roomFranchiseId;

    @Column(name = "player_id", nullable = false)
    private Long playerId;

    @Column(name = "lot_id")
    private Long lotId;

    @Column(name = "purchase_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal purchasePrice;

    @Column(name = "acquisition_type", nullable = false)
    private String acquisitionType = "AUCTION";

    @Column(name = "is_overseas", nullable = false)
    private Boolean overseas = false;

    @Column(name = "acquired_at", nullable = false)
    private OffsetDateTime acquiredAt;

    @PrePersist
    void onCreate() {
        if (acquiredAt == null) acquiredAt = OffsetDateTime.now();
    }
}
