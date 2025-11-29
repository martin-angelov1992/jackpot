package com.sporty.jackpot.contribution.factory.strategy;

import com.sporty.jackpot.config.JackpotConfig;
import com.sporty.jackpot.contribution.ContributionType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Variable Contribution: starts bigger, becomes lower as the pool increases.
 * Logic (Incremental Pool): Contribution % = Base % * (1 - (Current Pool - Initial Pool) / (Threshold - Initial Pool)).
 * Contribution is 0% once Current Pool hits or exceeds the Pool Threshold.
 * Configuration: Loads base percentage (0-100), pool threshold, and initial pool from configuration.
 */
@Component
public class VariableContributionStrategy implements IContributionStrategy {

    private static final BigDecimal ONE = BigDecimal.ONE;
    private static final BigDecimal HUNDRED = new BigDecimal("100"); // Constant for percentage conversion
    private static final int RATIO_SCALE = 10; // High precision for ratio calculation

    @Override
    public BigDecimal calculate(BigDecimal betAmount, BigDecimal currentPool, JackpotConfig jackpotConfig) {

        // --- Configuration Retrieval ---

        BigDecimal initialPool = jackpotConfig.getInitialPoolValue();
        BigDecimal poolThreshold = jackpotConfig.getContribution().getVariable().getPoolThreshold();
        // Base Percentage is read as 0-100 (e.g., 5.00 for 5%)
        BigDecimal basePercentageValue = jackpotConfig.getContribution().getVariable().getBasePercentage();

        // 1. Convert base percentage to a ratio (0-1) for calculation
        // E.g., 5.00 -> 0.05
        BigDecimal baseRatio = basePercentageValue.divide(HUNDRED, RATIO_SCALE, RoundingMode.HALF_UP);

        // --- Incremental Pool Calculation ---

        // Range of pool growth that causes reduction: (Threshold - Initial Pool)
        BigDecimal poolRange = poolThreshold.subtract(initialPool);

        // Amount of pool growth since initialization: (Current Pool - Initial Pool)
        BigDecimal incrementalPool = currentPool.subtract(initialPool);

        // Avoid division by zero if the range is zero or negative
        if (poolRange.compareTo(BigDecimal.ZERO) <= 0) {
            // If range is zero or negative, assume pool is at or above threshold, resulting in 0 contribution.
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        // Ratio of current incremental growth to the total range: (Incremental Pool / Pool Range)
        BigDecimal ratio;

        if (incrementalPool.compareTo(poolRange) >= 0) {
            // Case 1: Pool has reached or exceeded the threshold. Ratio is 1.0 (for full reduction).
            ratio = ONE;
        } else if (incrementalPool.compareTo(BigDecimal.ZERO) <= 0) {
            // Case 2: Pool hasn't grown past the initial seed. Ratio is 0, full base contribution applies.
            ratio = BigDecimal.ZERO;
        } else {
            // Case 3: Pool is growing. Calculate ratio with high precision.
            ratio = incrementalPool.divide(poolRange, RATIO_SCALE, RoundingMode.HALF_UP);
        }

        // --- Contribution Calculation ---

        // Calculate reduction factor (1 - Ratio)
        // This factor scales from 1.0 (at Initial Pool) down to 0.0 (at Threshold)
        BigDecimal reductionFactor = ONE.subtract(ratio);

        // Effective Contribution % (Ratio 0-1) = Base % (Ratio 0-1) * Reduction Factor
        BigDecimal effectiveRatio = baseRatio.multiply(reductionFactor);

        // Contribution Amount = Bet Amount * Effective Percentage (Ratio 0-1)
        return betAmount.multiply(effectiveRatio)
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Identifies the ConfigType this specific implementation handles for factory lookup.
     * @return ContributionType.VARIABLE
     */
    @Override
    public ContributionType getType() {
        return ContributionType.VARIABLE;
    }
}