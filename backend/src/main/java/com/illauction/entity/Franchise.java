
package com.illauction.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(
    name = "franchises",
    uniqueConstraints = {
        @UniqueConstraint(columnNames = "short_name")
    }
)
public class Franchise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(name = "short_name", nullable = false, unique = true)
    private String shortName;

    @Column(name = "starting_purse", nullable = false, precision = 10, scale = 2)
    private BigDecimal startingPurse = new BigDecimal("120.00");

    @Column(name = "remaining_purse", nullable = false, precision = 10, scale = 2)
    private BigDecimal remainingPurse = new BigDecimal("120.00");

    @Column(name = "total_rtm_cards", nullable = false)
    private Integer totalRtmCards = 2;

    @Column(name = "remaining_rtm_cards", nullable = false)
    private Integer remainingRtmCards = 2;

    @Column(name = "squad_count", nullable = false)
    private Integer squadCount = 0;

    @Column(name = "overseas_count", nullable = false)
    private Integer overseasCount = 0;

    public Franchise() {
    }

    public Franchise(String name, String shortName) {
        this.name = name;
        this.shortName = shortName;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getShortName() {
        return shortName;
    }

    public void setShortName(String shortName) {
        this.shortName = shortName;
    }

    public BigDecimal getStartingPurse() {
        return startingPurse;
    }

    public void setStartingPurse(BigDecimal startingPurse) {
        this.startingPurse = startingPurse;
    }

    public BigDecimal getRemainingPurse() {
        return remainingPurse;
    }

    public void setRemainingPurse(BigDecimal remainingPurse) {
        this.remainingPurse = remainingPurse;
    }

    public Integer getTotalRtmCards() {
        return totalRtmCards;
    }

    public void setTotalRtmCards(Integer totalRtmCards) {
        this.totalRtmCards = totalRtmCards;
    }

    public Integer getRemainingRtmCards() {
        return remainingRtmCards;
    }

    public void setRemainingRtmCards(Integer remainingRtmCards) {
        this.remainingRtmCards = remainingRtmCards;
    }

    public Integer getSquadCount() {
        return squadCount;
    }

    public void setSquadCount(Integer squadCount) {
        this.squadCount = squadCount;
    }

    public Integer getOverseasCount() {
        return overseasCount;
    }

    public void setOverseasCount(Integer overseasCount) {
        this.overseasCount = overseasCount;
    }
}

