package com.sporty.jackpot.reward.data.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import static jakarta.persistence.GenerationType.IDENTITY;

/**
 * Represents a record of a jackpot reward payout.
 */
@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JackpotReward {

    @Id
    @GeneratedValue(strategy = IDENTITY)
    private Long id;

    private String betId;
    private String userId;
    private String jackpotId;

    private BigDecimal jackpotRewardAmount;

    private LocalDateTime createdAt;
}