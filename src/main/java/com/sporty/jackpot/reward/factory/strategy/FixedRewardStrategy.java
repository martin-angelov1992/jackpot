package com.sporty.jackpot.reward.factory.strategy;

import com.sporty.jackpot.config.JackpotConfig;
import com.sporty.jackpot.config.RewardConfig;
import com.sporty.jackpot.reward.RewardType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;


/**
 * Fixed Reward Strategy: Calculates a constant win chance percentage.
 * Configuration: Loads the fixed percentage from configuration.
 */
@Component
public class FixedRewardStrategy implements IRewardStrategy {

    /**
     * Calculates the win chance as a fixed percentage, independent of the pool size.
     * @param currentPool The current value of the jackpot pool (ignored in this fixed strategy).
     * @return The fixed win chance percentage (0 to 100).
     */
    @Override
    public BigDecimal calculateWinChance(BigDecimal currentPool, JackpotConfig jackpotConfig) {
        // Return the fixed configured percentage
        return jackpotConfig.getReward()
                .getFixed().getBaseChance().setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Identifies the ConfigType this specific implementation handles for factory lookup.
     * @return ConfigType.FIXED
     */
    @Override
    public RewardType getType() {
        return RewardType.FIXED;
    }
}