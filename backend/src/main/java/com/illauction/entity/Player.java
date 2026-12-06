
package com.illauction.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "players", indexes = {
    @Index(name = "idx_player_name", columnList = "full_name"),
    @Index(name = "idx_player_country", columnList = "country"),
    @Index(name = "idx_player_role", columnList = "primary_role"),
    @Index(name = "idx_player_international_status", columnList = "international_status")
})
@Getter
@Setter
public class Player {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    private String country;
    private Integer age;
    private String photoUrl;

    private String primaryRole;
    private String secondaryRole;
    private String battingStyle;
    private String bowlingStyle;

    private String playerCategory;
    private BigDecimal basePrice;

    @Column(name = "international_status")
    private String internationalStatus;

    @Column(name = "played_in_ipl_2026", nullable = false)
    private Boolean playedInIpl2026 = false;

    private Integer firstIplSeason;
    private Integer lastIplSeason;

    private String originalFranchise;

    private Integer auctionNumber;
    private String auctionGroup;

    private Boolean isMarquee = false;
    private Boolean isProtected = false;

    private Integer matches;
    private Integer runs;
    private Integer wickets;

    private BigDecimal battingAverage;
    private BigDecimal strikeRate;
    private BigDecimal economyRate;

    private Boolean active = true;

    @PrePersist
    @PreUpdate
    public void applyDefaults() {
        if (playedInIpl2026 == null) {
            playedInIpl2026 = false;
        }
    }

    public Boolean getPlayedInIpl2026() {
        return playedInIpl2026;
    }

    public Boolean getIsMarquee() {
        return isMarquee;
    }

    public void setIsMarquee(Boolean isMarquee) {
        this.isMarquee = isMarquee;
    }

    public Boolean getIsProtected() {
        return isProtected;
    }

    public void setIsProtected(Boolean isProtected) {
        this.isProtected = isProtected;
    }

    public Boolean getActive() {
        return active;
    }
}

