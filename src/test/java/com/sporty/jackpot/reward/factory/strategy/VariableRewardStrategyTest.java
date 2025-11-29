package com.sporty.jackpot.reward.factory.strategy;

import com.sporty.jackpot.config.JackpotConfig;
import com.sporty.jackpot.config.RewardConfig;
import com.sporty.jackpot.config.RewardConfig.VariableReward;
import com.sporty.jackpot.reward.RewardType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the VariableRewardStrategy, which uses the Incremental Pool Formula:
 * Win Chance = Base Chance + (100% - Base Chance) * ((Current Pool - Initial Pool) / (Pool Limit - Initial Pool))
 * This ensures the chance starts at the Base Chance when the pool is at its initial value,
 * and scales up to 100% when the pool reaches the limit.
 */
@ExtendWith(MockitoExtension.class)
class VariableRewardStrategyTest {

    @InjectMocks
    private VariableRewardStrategy strategy;

    @Mock
    private RewardConfig mockRewardConfig;

    @Mock
    private JackpotConfig mockJackpotConfig; // Added to provide Initial Pool value

    @Mock
    private VariableReward mockVariableConfig;

    private static final BigDecimal HUNDRED_PERCENT = new BigDecimal("100.00");
    private static final BigDecimal BASE_CHANCE_PERCENTAGE = new BigDecimal("5.00"); // 5.00%
    private static final BigDecimal POOL_LIMIT = new BigDecimal("1000.00");
    private static final BigDecimal INITIAL_POOL = new BigDecimal("500.00"); // Initial pool value
    private static final BigDecimal POOL_RANGE = POOL_LIMIT.subtract(INITIAL_POOL); // 500.00
    private static final int SCALE = 2;

    // --- Test Cases based on Incremental Pool Formula ---

    /**
     * Test Case 1: Pool is exactly at the Initial Pool value (500.00).
     * Incremental Pool: 0.00 (500 - 500)
     * Ratio: 0 / 500 = 0.0
     * Win Chance: 5.00 + (95.00 * 0.0) = 5.00%
     */
    @Test
    @DisplayName("Test 1: Pool equals Initial Pool, returns Base Chance")
    void calculateWinChance_atInitialPool_returnsBaseChance() {
        // Configure RewardConfig
        when(mockRewardConfig.getVariable()).thenReturn(mockVariableConfig);
        when(mockVariableConfig.getBaseChance()).thenReturn(BASE_CHANCE_PERCENTAGE);
        when(mockVariableConfig.getPoolLimit()).thenReturn(POOL_LIMIT);

        when(mockJackpotConfig.getReward()).thenReturn(mockRewardConfig);
        // Configure JackpotConfig (Initial Pool)
        when(mockJackpotConfig.getInitialPoolValue()).thenReturn(INITIAL_POOL);

        // GIVEN
        BigDecimal currentPool = INITIAL_POOL;

        // WHEN
        BigDecimal winChance = strategy.calculateWinChance(currentPool, mockJackpotConfig);

        // THEN
        BigDecimal expected = BASE_CHANCE_PERCENTAGE.setScale(SCALE, RoundingMode.HALF_UP);
        assertEquals(expected, winChance, "Win chance must be 5.00% (Base Chance) when current pool equals initial pool.");
    }

    /**
     * Test Case 2: Pool is halfway between Initial Pool and Pool Limit.
     * Current Pool: 750.00
     * Incremental Pool: 250.00 (750 - 500)
     * Ratio: 250 / 500 = 0.5
     * Win Chance: 5.00 + (95.00 * 0.5) = 5.00 + 47.50 = 52.50%
     */
    @Test
    @DisplayName("Test 2: Pool is halfway to Limit, returns 52.50% Chance")
    void calculateWinChance_halfwayToLimit_returnsScaledChance() {
        // GIVEN
        // Configure RewardConfig
        when(mockRewardConfig.getVariable()).thenReturn(mockVariableConfig);
        when(mockVariableConfig.getBaseChance()).thenReturn(BASE_CHANCE_PERCENTAGE);
        when(mockVariableConfig.getPoolLimit()).thenReturn(POOL_LIMIT);

        when(mockJackpotConfig.getReward()).thenReturn(mockRewardConfig);
        // Configure JackpotConfig (Initial Pool)
        when(mockJackpotConfig.getInitialPoolValue()).thenReturn(INITIAL_POOL);

        BigDecimal currentPool = new BigDecimal("750.00");

        // WHEN
        BigDecimal winChance = strategy.calculateWinChance(currentPool, mockJackpotConfig);

        // THEN
        BigDecimal expected = new BigDecimal("52.50").setScale(SCALE, RoundingMode.HALF_UP);
        assertEquals(expected, winChance, "Win chance should be 52.50% when pool is halfway to the limit.");
    }

    /**
     * Test Case 3: Pool is exactly at the Pool Limit (1000.00).
     * Incremental Pool: 500.00 (1000 - 500)
     * Ratio: 500 / 500 = 1.0
     * Win Chance: 5.00 + (95.00 * 1.0) = 100.00%
     */
    @Test
    @DisplayName("Test 3: Pool is at Pool Limit, returns 100.00% Chance")
    void calculateWinChance_atPoolLimit_returnsFullChance() {
        // GIVEN
        // Configure RewardConfig
        when(mockRewardConfig.getVariable()).thenReturn(mockVariableConfig);
        when(mockVariableConfig.getBaseChance()).thenReturn(BASE_CHANCE_PERCENTAGE);
        when(mockVariableConfig.getPoolLimit()).thenReturn(POOL_LIMIT);

        when(mockJackpotConfig.getReward()).thenReturn(mockRewardConfig);
        // Configure JackpotConfig (Initial Pool)
        when(mockJackpotConfig.getInitialPoolValue()).thenReturn(INITIAL_POOL);

        BigDecimal currentPool = POOL_LIMIT;

        // WHEN
        BigDecimal winChance = strategy.calculateWinChance(currentPool, mockJackpotConfig);

        // THEN
        BigDecimal expected = HUNDRED_PERCENT.setScale(SCALE, RoundingMode.HALF_UP);
        assertEquals(expected, winChance, "Win chance must be 100.00% when pool hits the limit.");
    }

    /**
     * Test Case 4: Pool exceeds the Pool Limit (1500.00).
     * Incremental Pool: 1000.00
     * Ratio: 1000 / 500 = 2.0 (Formula should cap the ratio at 1.0 or the result at 100%)
     * Expected: 100.00%
     */
    @Test
    @DisplayName("Test 4: Pool exceeds Pool Limit, returns 100.00% Chance (Capped)")
    void calculateWinChance_exceedsPoolLimit_returnsFullChanceCapped() {
        // GIVEN
        // Configure RewardConfig
        when(mockRewardConfig.getVariable()).thenReturn(mockVariableConfig);
        when(mockVariableConfig.getBaseChance()).thenReturn(BASE_CHANCE_PERCENTAGE);
        when(mockVariableConfig.getPoolLimit()).thenReturn(POOL_LIMIT);

        when(mockJackpotConfig.getReward()).thenReturn(mockRewardConfig);
        // Configure JackpotConfig (Initial Pool)
        when(mockJackpotConfig.getInitialPoolValue()).thenReturn(INITIAL_POOL);
        BigDecimal currentPool = new BigDecimal("1500.00");

        // WHEN
        BigDecimal winChance = strategy.calculateWinChance(currentPool, mockJackpotConfig);

        // THEN
        BigDecimal expected = HUNDRED_PERCENT.setScale(SCALE, RoundingMode.HALF_UP);
        assertEquals(expected, winChance, "Win chance must be capped at 100.00% when pool exceeds limit.");
    }

    /**
     * Test Case 5: Pool is below the Initial Pool (e.g., if the pool was reset to 0 by mistake).
     * Current Pool: 250.00
     * Incremental Pool: -250.00 (250 - 500)
     * Ratio: -250 / 500 = -0.5 (Formula should cap the ratio at 0.0 or the result at Base Chance)
     * Win Chance: 5.00 + (95.00 * 0.0) = 5.00%
     */
    @Test
    @DisplayName("Test 5: Pool is below Initial Pool, returns Base Chance (Capped)")
    void calculateWinChance_belowInitialPool_returnsBaseChanceCapped() {
        // GIVEN
        // Configure RewardConfig
        when(mockRewardConfig.getVariable()).thenReturn(mockVariableConfig);
        when(mockVariableConfig.getBaseChance()).thenReturn(BASE_CHANCE_PERCENTAGE);
        when(mockVariableConfig.getPoolLimit()).thenReturn(POOL_LIMIT);

        when(mockJackpotConfig.getReward()).thenReturn(mockRewardConfig);
        // Configure JackpotConfig (Initial Pool)
        when(mockJackpotConfig.getInitialPoolValue()).thenReturn(INITIAL_POOL);
        BigDecimal currentPool = new BigDecimal("250.00");

        // WHEN
        BigDecimal winChance = strategy.calculateWinChance(currentPool, mockJackpotConfig);

        // THEN
        BigDecimal expected = BASE_CHANCE_PERCENTAGE.setScale(SCALE, RoundingMode.HALF_UP);
        assertEquals(expected, winChance, "Win chance must be 5.00% (Base Chance) when pool is below initial pool.");
    }

    /**
     * Test Case 6: Verification of the type method.
     */
    @Test
    @DisplayName("Test 6: getType returns VARIABLE")
    void getType_returnsVariable() {
        assertEquals(RewardType.VARIABLE, strategy.getType(), "getType should return VARIABLE.");
    }
}