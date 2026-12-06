package com.illauction.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.OffsetDateTime;

@Entity
@Table(name = "room_managers",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_room_manager_key",
        columnNames = {"room_id", "manager_key"}))
@Getter
@Setter
public class RoomManager {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_id", nullable = false)
    private Long roomId;

    @Column(name = "room_franchise_id", nullable = false)
    private Long roomFranchiseId;

    @Column(name = "manager_key", nullable = false)
    private String managerKey;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Column(name = "manager_role", nullable = false)
    private String managerRole = "MANAGER";

    @Column(name = "is_connected", nullable = false)
    private Boolean connected = false;

    @Column(name = "joined_at", nullable = false)
    private OffsetDateTime joinedAt;

    @Column(name = "last_seen_at")
    private OffsetDateTime lastSeenAt;

    @PrePersist
    void onCreate() {
        if (joinedAt == null) joinedAt = OffsetDateTime.now();
    }
}
