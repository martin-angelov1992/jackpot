package com.sporty.jackpot.contribution.factory.strategy;

import com.sporty.jackpot.config.ContributionConfig;
import com.sporty.jackpot.config.ContributionConfig.VariableContribution;
import com.sporty.jackpot.config.JackpotConfig;
import com.sporty.jackpot.contribution.ContributionType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the VariableContributionStrategy, which uses the Incremental Pool Formula:
 * Contribution % = Base % * (1 - ((Current Pool - Initial Pool) / (Threshold - Initial Pool)))
 * This results in a higher contribution when the pool is close to the initial value,
 * dropping to 0% contribution when the pool reaches the threshold.
 * NOTE: Base Percentage is configured as 0-100 (e.g., 5.00) and must be converted to a ratio (0.05)
 * for use in the calculation.
 */
@ExtendWith(MockitoExtension.class)
class VariableContributionStrategyTest {

    @InjectMocks
    private VariableContributionStrategy strategy;

    @Mock
    private ContributionConfig mockContributionConfig;

    @Mock
    private JackpotConfig mockJackpotConfig;

    @Mock
    private VariableContribution mockVariableConfig;

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal BET_AMOUNT = new BigDecimal("100.00");
    private static final BigDecimal BASE_PERCENTAGE_CONFIG = new BigDecimal("5.00"); // Config value (0-100)
    private static final BigDecimal POOL_THRESHOLD = new BigDecimal("1000.00");
    private static final BigDecimal INITIAL_POOL = new BigDecimal("500.00"); // Initial pool value
    private static final BigDecimal POOL_RANGE = POOL_THRESHOLD.subtract(INITIAL_POOL); // 500.00
    private static final int SCALE = 2;

    /**
     * Test Case 1: Pool is exactly at the Initial Pool value (500.00).
     * Calculation: 100.00 * (5.00/100) * (1 - (500.00 - 500.00) / 500.00)
     * = 100.00 * 0.05 * (1 - 0) = 5.00
     */
    @Test
    @DisplayName("Test 1: Pool equals Initial Pool, returns Full Base Contribution (5.00)")
    void calculate_atInitialPool_returnsFullBaseContribution() {
        // GIVEN
        // Configure Mocks to represent the test setup
        when(mockJackpotConfig.getContribution()).thenReturn(mockContributionConfig);
        when(mockContributionConfig.getVariable()).thenReturn(mockVariableConfig);

        when(mockVariableConfig.getBasePercentage()).thenReturn(BASE_PERCENTAGE_CONFIG);
        when(mockVariableConfig.getPoolThreshold()).thenReturn(POOL_THRESHOLD);
        when(mockJackpotConfig.getInitialPoolValue()).thenReturn(INITIAL_POOL);
        BigDecimal currentPool = INITIAL_POOL;
        BigDecimal expected = new BigDecimal("5.00");

        // WHEN
        BigDecimal contribution = strategy.calculate(BET_AMOUNT, currentPool, mockJackpotConfig);

        // THEN
        assertEquals(expected, contribution, "Contribution must be 5.00 (full base) when current pool equals initial pool.");
    }

    /**
     * Test Case 2: Pool is halfway between Initial Pool (500.00) and Threshold (1000.00).
     * Current Pool: 750.00
     * Calculation: 100.00 * 0.05 * (1 - (750.00 - 500.00) / 500.00)
     * = 100.00 * 0.05 * (1 - 0.5) = 100.00 * 0.05 * 0.5 = 2.50
     */
    @Test
    @DisplayName("Test 2: Pool is halfway to Threshold, returns Half Base Contribution (2.50)")
    void calculate_halfwayToThreshold_returnsHalfContribution() {
        // GIVEN
        // Configure Mocks to represent the test setup
        when(mockJackpotConfig.getContribution()).thenReturn(mockContributionConfig);
        when(mockContributionConfig.getVariable()).thenReturn(mockVariableConfig);

        when(mockVariableConfig.getBasePercentage()).thenReturn(BASE_PERCENTAGE_CONFIG);
        when(mockVariableConfig.getPoolThreshold()).thenReturn(POOL_THRESHOLD);
        when(mockJackpotConfig.getInitialPoolValue()).thenReturn(INITIAL_POOL);
        BigDecimal currentPool = new BigDecimal("750.00");
        BigDecimal expected = new BigDecimal("2.50");

        // WHEN
        BigDecimal contribution = strategy.calculate(BET_AMOUNT, currentPool, mockJackpotConfig);

        // THEN
        assertEquals(expected, contribution, "Contribution should be 2.50 (half of base) when pool is halfway to threshold.");
    }

    /**
     * Test Case 3: Pool is exactly at the Threshold (1000.00).
     * Current Pool: 1000.00
     * Calculation: 100.00 * 0.05 * (1 - (1000.00 - 500.00) / 500.00)
     * = 100.00 * 0.05 * (1 - 1.0) = 0.00
     */
    @Test
    @DisplayName("Test 3: Pool is at Threshold, returns Zero Contribution (0.00)")
    void calculate_atThreshold_returnsZeroContribution() {
        // GIVEN
        // Configure Mocks to represent the test setup
        when(mockJackpotConfig.getContribution()).thenReturn(mockContributionConfig);
        when(mockContributionConfig.getVariable()).thenReturn(mockVariableConfig);

        when(mockVariableConfig.getBasePercentage()).thenReturn(BASE_PERCENTAGE_CONFIG);
        when(mockVariableConfig.getPoolThreshold()).thenReturn(POOL_THRESHOLD);
        when(mockJackpotConfig.getInitialPoolValue()).thenReturn(INITIAL_POOL);
        BigDecimal currentPool = POOL_THRESHOLD;
        BigDecimal expected = BigDecimal.ZERO.setScale(2);

        // WHEN
        BigDecimal contribution = strategy.calculate(BET_AMOUNT, currentPool, mockJackpotConfig);

        // THEN
        assertEquals(expected, contribution, "Contribution must be 0.00 when pool hits the threshold.");
    }

    /**
     * Test Case 4: Pool exceeds the Threshold (1500.00).
     * Current Pool: 1500.00
     * Calculation: Factor (1 - Ratio) becomes negative but is capped at 0.0 in the service logic.
     * Expected Contribution: 0.00
     */
    @Test
    @DisplayName("Test 4: Pool exceeds Threshold, returns Zero Contribution (0.00)")
    void calculate_exceedsThreshold_returnsZeroContribution() {
        // GIVEN
        // Configure Mocks to represent the test setup
        when(mockJackpotConfig.getContribution()).thenReturn(mockContributionConfig);
        when(mockContributionConfig.getVariable()).thenReturn(mockVariableConfig);

        when(mockVariableConfig.getBasePercentage()).thenReturn(BASE_PERCENTAGE_CONFIG);
        when(mockVariableConfig.getPoolThreshold()).thenReturn(POOL_THRESHOLD);
        when(mockJackpotConfig.getInitialPoolValue()).thenReturn(INITIAL_POOL);
        BigDecimal currentPool = new BigDecimal("1500.00");
        BigDecimal expected = BigDecimal.ZERO.setScale(2);

        // WHEN
        BigDecimal contribution = strategy.calculate(BET_AMOUNT, currentPool, mockJackpotConfig);

        // THEN
        assertEquals(expected, contribution, "Contribution must be 0.00 when pool exceeds threshold.");
    }

    /**
     * Test Case 5: Pool is below the Initial Pool (250.00).
     * Current Pool: 250.00
     * Calculation: Factor (1 - Ratio) becomes greater than 1.0 but is conceptually capped at 1.0.
     * The service logic for the ratio handles this by setting ratio to 0.0 when incremental pool <= 0.
     * Calculation: 100.00 * 0.05 * (1 - 0) = 5.00
     */
    @Test
    @DisplayName("Test 5: Pool is below Initial Pool, returns Full Base Contribution (5.00)")
    void calculate_belowInitialPool_returnsFullBaseContribution() {
        // GIVEN
        // Configure Mocks to represent the test setup
        when(mockJackpotConfig.getContribution()).thenReturn(mockContributionConfig);
        when(mockContributionConfig.getVariable()).thenReturn(mockVariableConfig);

        when(mockVariableConfig.getBasePercentage()).thenReturn(BASE_PERCENTAGE_CONFIG);
        when(mockVariableConfig.getPoolThreshold()).thenReturn(POOL_THRESHOLD);
        when(mockJackpotConfig.getInitialPoolValue()).thenReturn(INITIAL_POOL);
        BigDecimal currentPool = new BigDecimal("250.00");
        BigDecimal expected = new BigDecimal("5.00");

        // WHEN
        BigDecimal contribution = strategy.calculate(BET_AMOUNT, currentPool, mockJackpotConfig);

        // THEN
        assertEquals(expected, contribution, "Contribution must be 5.00 (full base) when pool is below initial pool.");
    }

    /**
     * Test Case 6: Verification of the type method.
     */
    @Test
    @DisplayName("Test 6: getType returns VARIABLE")
    void getType_returnsVariable() {
        assertEquals(ContributionType.VARIABLE, strategy.getType(), "getType should return VARIABLE.");
    }
}