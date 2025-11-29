package com.sporty.jackpot.reward.factory.strategy;

import com.sporty.jackpot.config.JackpotConfig;
import com.sporty.jackpot.config.RewardConfig;
import com.sporty.jackpot.reward.RewardType;

import java.math.BigDecimal;

/**
 * Strategy interface for calculating the chance of winning the jackpot reward.
 */
public interface IRewardStrategy {

    /**
     * Calculates the win chance percentage (0.0 to 100.0) based on the current pool size.
     * @param currentPool The current value of the jackpot pool.
     * @return The calculated win chance percentage (BigDecimal, 0 to 100).
     */
    BigDecimal calculateWinChance(BigDecimal currentPool, JackpotConfig jackpotConfig);

    /**
     * Identifies the ConfigType this specific implementation handles.
     * This is used by the StrategyFactory for type-safe mapping.
     * @return The ConfigType (FIXED or VARIABLE).
     */
    RewardType getType();
}