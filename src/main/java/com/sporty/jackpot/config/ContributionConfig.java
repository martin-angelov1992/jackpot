package com.sporty.jackpot.config;

import lombok.Data;
import java.math.BigDecimal;

/**
 * Defines the structure for the 'contribution' block under a jackpot configuration.
 * Uses nested classes to represent the strategy types.
 */
@Data
public class ContributionConfig {
    private FixedContribution fixed;
    private VariableContribution variable;

    @Data
    public static class FixedContribution {
        private BigDecimal amountPerStake; // Only used for the FIXED strategy
    }

    @Data
    public static class VariableContribution {
        private BigDecimal basePercentage;
        private BigDecimal poolThreshold;
    }
}