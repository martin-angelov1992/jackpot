package com.sporty.jackpot.reward.factory.strategy;

import com.sporty.jackpot.config.JackpotConfig;
import com.sporty.jackpot.config.RewardConfig;
import com.sporty.jackpot.reward.RewardType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Variable Reward Strategy:
 * The chance for a reward starts small and increases as the jackpot pool grows.
 * The chance reaches 100% when the pool hits a predefined 'pool-limit'.
 * Formula (Incremental Pool): Win Chance = Base Chance + (1 - Base Chance) * ((Current Pool - Initial Pool) / (Pool Limit - Initial Pool))
 * Chance is capped at 100.00%.
 * NOTE: Base Chance is read from configuration as a 0-100 percentage (e.g., 5.00 for 5%).
 */
@Component
public class VariableRewardStrategy implements IRewardStrategy {

    private static final BigDecimal HUNDRED_PERCENT = new BigDecimal("100.00");
    private static final BigDecimal ONE = BigDecimal.ONE;
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    /**
     * Calculates the win chance percentage based on the current jackpot pool value.
     * The returned value is a percentage (e.g., 5.00 for 5%).
     *
     * @param currentPool The value of the jackpot pool (after the current contribution).
     * @param jackpotConfig The reward configuration, where baseChance is a 0-100 percentage.
     * @return The win chance as a percentage (capped at 100.00%).
     */
    @Override
    public BigDecimal calculateWinChance(BigDecimal currentPool, JackpotConfig jackpotConfig) {

        // Assuming Initial Pool is available via config for the correct calculation space
        // If the initial pool is 0, this reverts to the original formula.
        BigDecimal initialPool = jackpotConfig.getInitialPoolValue();
        BigDecimal poolLimit = jackpotConfig.getReward().getVariable().getPoolLimit();

        // 1. Convert Base Chance from percentage (0-100) to ratio (0-1)
        BigDecimal baseChanceRatio = jackpotConfig.getReward()
                .getVariable().getBaseChance().divide(HUNDRED, 10, RoundingMode.HALF_UP);

        // Calculate the effective pool range: Pool Limit - Initial Pool
        BigDecimal poolRange = poolLimit.subtract(initialPool);

        // Calculate the amount accumulated since the pool reset (or seed)
        BigDecimal incrementalPool = currentPool.subtract(initialPool);

        // 2. Calculate the ratio of incremental growth to the total pool range
        BigDecimal ratio;

        if (poolRange.compareTo(BigDecimal.ZERO) <= 0 || incrementalPool.compareTo(BigDecimal.ZERO) <= 0) {
            // If the pool hasn't started growing (Pool <= Initial Pool) or range is invalid/zero, use 0 ratio.
            // Exception: If the pool is exactly at the limit and limit == initialPool, this should still cap the ratio at 1
            if (currentPool.compareTo(poolLimit) >= 0 && poolRange.compareTo(BigDecimal.ZERO) > 0) {
                ratio = ONE;
            } else {
                ratio = BigDecimal.ZERO;
            }
        } else {
            // Use a high scale for accurate ratio calculation: (Current Pool - Initial Pool) / (Pool Limit - Initial Pool)
            ratio = incrementalPool.divide(poolRange, 10, RoundingMode.HALF_UP);
        }

        // 3. Calculate the incremental chance factor: (1 - Base Chance Ratio) * Ratio
        // The term (1 - Base Chance Ratio) is the maximum possible chance increase (from base to 100%).
        BigDecimal maxIncrementFactor = ONE.subtract(baseChanceRatio);

        // Ensure ratio is capped at 1.0 to prevent chance from exceeding 100% due to overgrowth
        if (ratio.compareTo(ONE) > 0) {
            ratio = ONE;
        }

        BigDecimal incrementalChance = maxIncrementFactor.multiply(ratio);

        // 4. Final Chance (as ratio): Base Chance Ratio + Incremental Chance
        BigDecimal finalChanceRatio = baseChanceRatio.add(incrementalChance);

        // 5. Convert final ratio back to Percentage (0.00 to 100.00)
        BigDecimal finalChancePercentage = finalChanceRatio.multiply(HUNDRED)
                .setScale(2, RoundingMode.HALF_UP);

        // 6. Explicitly cap at 100.00%
        if (finalChancePercentage.compareTo(HUNDRED_PERCENT) > 0) {
            return HUNDRED_PERCENT;
        }

        return finalChancePercentage;
    }

    /**
     * Identifies the ConfigType this specific implementation handles for factory lookup.
     * @return ConfigType.VARIABLE
     */
    @Override
    public RewardType getType() {
        return RewardType.VARIABLE;
    }
}