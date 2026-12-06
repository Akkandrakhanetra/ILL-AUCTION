package com.illauction.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "ai_franchise_priority_targets",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_ai_franchise_priority_target",
        columnNames = {"franchise_id", "player_id"}
    ))
@Getter
@Setter
public class AiFranchisePriorityTarget {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "franchise_id", nullable = false)
    private Long franchiseId;

    @Column(name = "player_id", nullable = false)
    private Long playerId;

    @Column(name = "minimum_target_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal minimumTargetPrice;

    @Column(name = "is_active", nullable = false)
    private Boolean active = true;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = OffsetDateTime.now();
    }
}
