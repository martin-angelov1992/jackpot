package com.sporty.jackpot.config;

import lombok.Data;
import java.math.BigDecimal;

/**
 * Defines the structure for the 'reward' block under a jackpot configuration.
 * Uses nested classes to represent the strategy types.
 */
@Data
public class RewardConfig {
    private FixedReward fixed;
    private VariableReward variable;

    @Data
    public static class FixedReward {
        private BigDecimal baseChance; // Chance to win
    }

    @Data
    public static class VariableReward {
        private BigDecimal baseChance; // Min chance (when pool is small)
        private BigDecimal poolLimit;  // Pool size at which chance reaches 100%
    }
}