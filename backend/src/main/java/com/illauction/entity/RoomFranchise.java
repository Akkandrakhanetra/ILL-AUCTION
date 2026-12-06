package com.illauction.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "room_franchises",
    uniqueConstraints = {
        @UniqueConstraint(name = "uq_room_franchise",
            columnNames = {"room_id", "franchise_id"}),
        @UniqueConstraint(name = "uq_room_franchise_id",
            columnNames = {"room_id", "id"})
    })
@Getter
@Setter
public class RoomFranchise {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_id", nullable = false)
    private Long roomId;

    @Column(name = "franchise_id", nullable = false)
    private Long franchiseId;

    @Column(name = "is_human_controlled", nullable = false)
    private Boolean humanControlled = false;

    @Column(nullable = false)
    private BigDecimal purse = new BigDecimal("120.00");

    @Column(name = "remaining_purse", nullable = false)
    private BigDecimal remainingPurse = new BigDecimal("120.00");

    @Column(name = "total_rtm_cards", nullable = false)
    private Integer totalRtmCards = 2;

    @Column(name = "remaining_rtm_cards", nullable = false)
    private Integer remainingRtmCards = 2;

    @Column(name = "squad_count", nullable = false)
    private Integer squadCount = 0;

    @Column(name = "overseas_count", nullable = false)
    private Integer overseasCount = 0;

    @Column(name = "manager_submitted", nullable = false)
    private Boolean managerSubmitted = false;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = OffsetDateTime.now();
    }
}
