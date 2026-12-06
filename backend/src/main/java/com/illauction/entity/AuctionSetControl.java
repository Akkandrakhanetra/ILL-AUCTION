package com.illauction.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.OffsetDateTime;

@Entity
@Table(
    name = "auction_set_controls",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_room_auction_set",
        columnNames = {"room_id", "auction_round", "category", "set_number"}
    )
)
@Getter
@Setter
public class AuctionSetControl {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_id", nullable = false)
    private Long roomId;

    @Column(name = "auction_round", nullable = false)
    private String auctionRound;

    @Column(nullable = false)
    private String category;

    @Column(name = "set_number", nullable = false)
    private Integer setNumber;

    @Column(name = "human_participation", nullable = false)
    private Boolean humanParticipation = true;

    @Column(name = "excluded_room_franchise_id")
    private Long excludedRoomFranchiseId;

    @Column(nullable = false)
    private String status = "PENDING";

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @PrePersist
    void onCreate() {
        OffsetDateTime now = OffsetDateTime.now();
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }
}
