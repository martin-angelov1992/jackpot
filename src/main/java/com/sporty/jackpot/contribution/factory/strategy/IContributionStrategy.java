package com.sporty.jackpot.contribution.factory.strategy;

import com.sporty.jackpot.config.ContributionConfig;
import com.sporty.jackpot.config.JackpotConfig;
import com.sporty.jackpot.contribution.ContributionType;

import java.math.BigDecimal;

/**
 * Strategy interface for calculating the contribution amount from a bet to the jackpot pool.
 */
public interface IContributionStrategy {

    /**
     * Calculates the contribution based on the bet amount and the current pool size.
     * @param betAmount The amount of the user's bet.
     * @param jackpotConfig The current value of the jackpot pool.
     * @return The calculated contribution amount.
     */
    BigDecimal calculate(BigDecimal betAmount, BigDecimal currentPool, JackpotConfig jackpotConfig);

    /**
     * Identifies the ConfigType this specific implementation handles.
     * This is used by the StrategyFactory for type-safe mapping.
     * @return The ConfigType (FIXED or VARIABLE).
     */
    ContributionType getType();
}