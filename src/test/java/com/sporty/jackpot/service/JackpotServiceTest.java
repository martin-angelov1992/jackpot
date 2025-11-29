package com.sporty.jackpot.service;

import com.jackpot.model.generated.RewardResponse;
import com.sporty.bet.kafka.event.BetPlacedEvent;
import com.sporty.jackpot.config.JackpotConfig;
import com.sporty.jackpot.config.JackpotProperties;
import com.sporty.jackpot.contribution.ContributionType;
import com.sporty.jackpot.contribution.data.entity.JackpotContribution;
import com.sporty.jackpot.contribution.data.repository.JackpotContributionRepository;
import com.sporty.jackpot.contribution.factory.ContributionStrategyFactory;
import com.sporty.jackpot.contribution.factory.strategy.IContributionStrategy;
import com.sporty.jackpot.reward.RewardType;
import com.sporty.jackpot.reward.data.entity.JackpotReward;
import com.sporty.jackpot.reward.data.repository.JackpotRewardRepository;
import com.sporty.jackpot.reward.factory.RewardStrategyFactory;
import com.sporty.jackpot.reward.factory.strategy.IRewardStrategy;
import com.sporty.randomizer.service.RandomizerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JackpotServiceTest {

    private static final String JACKPOT_ID = "mega_pool";
    private static final String BET_ID = "bet123";
    private static final String USER_ID = "user456";
    private static final BigDecimal INITIAL_POOL_VALUE = new BigDecimal("100.00");
    private static final BigDecimal BET_AMOUNT = new BigDecimal("2.00");
    private static final BigDecimal WIN_CHANCE = new BigDecimal("10.00");
    private static final LocalDateTime NOW = LocalDateTime.now();

    @Mock
    private JackpotProperties jackpotProperties;
    @Mock
    private JackpotContributionRepository contributionRepository;
    @Mock
    private JackpotRewardRepository rewardRepository;
    @Mock
    private ContributionStrategyFactory contributionStrategyFactory;
    @Mock
    private RewardStrategyFactory rewardStrategyFactory;
    @Mock
    private RandomizerService randomizerService;

    // Strategy Mocks
    @Mock
    private IContributionStrategy contributionStrategy;
    @Mock
    private IRewardStrategy rewardStrategy;

    @InjectMocks
    private JackpotService jackpotService;

    // Common setup objects
    private JackpotConfig config;
    private BetPlacedEvent event;

    @BeforeEach
    void setUp() {
        // Setup common config
        config = mock(JackpotConfig.class);

        // Setup common event
        event = new BetPlacedEvent(NOW, BET_ID, USER_ID, JACKPOT_ID, BET_AMOUNT);
    }

    /**
     * Test case 1: First bet, no win.
     * Verifies that the initial pool value is used and contribution is calculated and saved.
     */
    @Test
    void processEvent_firstBetNoWin_initializesPoolCorrectly() {
        // ARRANGE: Setup required stubs for processEvent
        when(config.getId()).thenReturn(JACKPOT_ID);
        when(config.getInitialPoolValue()).thenReturn(INITIAL_POOL_VALUE);
        when(config.getContributionType()).thenReturn(ContributionType.FIXED);
        when(config.getRewardType()).thenReturn(RewardType.VARIABLE);

        when(jackpotProperties.getConfigurationById(JACKPOT_ID)).thenReturn(config);
        when(contributionStrategyFactory.getStrategy(ContributionType.FIXED)).thenReturn(contributionStrategy);
        when(rewardStrategyFactory.getStrategy(RewardType.VARIABLE)).thenReturn(rewardStrategy);

        // 1. Mock getLastContributionToCurrentPool to return empty (first bet)
        when(contributionRepository.findTopByJackpotIdOrderByCreatedAtDesc(JACKPOT_ID)).thenReturn(Optional.empty());
        when(rewardRepository.findTopByJackpotIdOrderByCreatedAtDesc(JACKPOT_ID)).thenReturn(Optional.empty());

        // 2. Calculate expected values
        BigDecimal expectedContribution = new BigDecimal("0.10"); // 5% of 2.00
        BigDecimal expectedFinalPool = new BigDecimal("100.10"); // 100.00 + 0.10

        // 3. Mock Contribution
        when(contributionStrategy.calculate(BET_AMOUNT, INITIAL_POOL_VALUE, config))
                .thenReturn(expectedContribution);

        // 4. Mock Win Chance & Randomizer (LOSS)
        when(rewardStrategy.calculateWinChance(expectedFinalPool, config)).thenReturn(WIN_CHANCE);
        when(randomizerService.nextDouble(100.0)).thenReturn(20.0); // Roll > 10.0 (LOSS)

        // 5. Build the expected object passed to the repository (without time/ID)
        JackpotContribution expectedContributionRecord = JackpotContribution.builder()
                .betId(BET_ID)
                .userId(USER_ID)
                .jackpotId(JACKPOT_ID)
                .stakeAmount(BET_AMOUNT)
                .contributionAmount(expectedContribution)
                .currentJackpotAmount(expectedFinalPool)
                .createdAt(event.getTimestamp())
                .build();

        // ACT
        jackpotService.processEvent(event);

        // ASSERT
        // Verify Contribution was saved with the expected object
        // We rely on JackpotContribution's equals/hashCode to verify the content.
        verify(contributionRepository, times(1)).save(expectedContributionRecord);

        // Verify Reward was NOT saved (no win)
        verify(rewardRepository, never()).save(any(JackpotReward.class));
    }

    /**
     * Test case 2: Subsequent bet, no win.
     * Verifies that the previous contribution's pool value is retrieved and used.
     */
    @Test
    void processEvent_subsequentBetNoWin_updatesPoolCorrectly() {
        // ARRANGE: Setup required stubs for processEvent
        when(config.getId()).thenReturn(JACKPOT_ID);
        when(config.getInitialPoolValue()).thenReturn(INITIAL_POOL_VALUE);
        when(config.getContributionType()).thenReturn(ContributionType.FIXED);
        when(config.getRewardType()).thenReturn(RewardType.VARIABLE);

        when(jackpotProperties.getConfigurationById(JACKPOT_ID)).thenReturn(config);
        when(contributionStrategyFactory.getStrategy(ContributionType.FIXED)).thenReturn(contributionStrategy);
        when(rewardStrategyFactory.getStrategy(RewardType.VARIABLE)).thenReturn(rewardStrategy);

        BigDecimal previousPool = new BigDecimal("150.50");
        JackpotContribution lastContribution = mock(JackpotContribution.class);
        when(lastContribution.getCurrentJackpotAmount()).thenReturn(previousPool);

        // 1. Mock Last Reward lookup and Last Contribution lookup
        when(rewardRepository.findTopByJackpotIdOrderByCreatedAtDesc(JACKPOT_ID)).thenReturn(Optional.empty());
        when(contributionRepository.findTopByJackpotIdOrderByCreatedAtDesc(JACKPOT_ID)).thenReturn(Optional.of(lastContribution));

        // 2. Calculate expected values
        BigDecimal expectedContribution = new BigDecimal("0.10"); // 5% of 2.00
        BigDecimal expectedFinalPool = new BigDecimal("150.60"); // 150.50 + 0.10

        // 3. Mock Contribution
        when(contributionStrategy.calculate(BET_AMOUNT, previousPool, config))
                .thenReturn(expectedContribution);

        // 4. Mock Win Chance & Randomizer (LOSS)
        when(rewardStrategy.calculateWinChance(expectedFinalPool, config)).thenReturn(WIN_CHANCE);
        when(randomizerService.nextDouble(100.0)).thenReturn(10.01); // LOSS

        // 5. Build the expected object passed to the repository (without time/ID)
        JackpotContribution expectedContributionRecord = JackpotContribution.builder()
                .betId(BET_ID)
                .jackpotId(JACKPOT_ID)
                .userId(USER_ID)
                .createdAt(event.getTimestamp())
                .stakeAmount(BET_AMOUNT)
                .contributionAmount(expectedContribution)
                .currentJackpotAmount(expectedFinalPool)
                .build();

        // ACT
        jackpotService.processEvent(event);

        // ASSERT
        // Verify Contribution was saved with the expected object
        verify(contributionRepository, times(1)).save(expectedContributionRecord);
        verify(rewardRepository, never()).save(any(JackpotReward.class));
    }


    /**
     * Test case 3: Bet wins the jackpot.
     * Verifies that both contribution and reward records are saved.
     */
    @Test
    void processEvent_betWinsJackpot_savesContributionAndReward() {
        // ARRANGE: Setup required stubs for processEvent
        when(config.getId()).thenReturn(JACKPOT_ID);
        when(config.getInitialPoolValue()).thenReturn(INITIAL_POOL_VALUE);
        when(config.getContributionType()).thenReturn(ContributionType.FIXED);
        when(config.getRewardType()).thenReturn(RewardType.VARIABLE);

        when(jackpotProperties.getConfigurationById(JACKPOT_ID)).thenReturn(config);
        when(contributionStrategyFactory.getStrategy(ContributionType.FIXED)).thenReturn(contributionStrategy);
        when(rewardStrategyFactory.getStrategy(RewardType.VARIABLE)).thenReturn(rewardStrategy);

        BigDecimal previousPool = new BigDecimal("500.00");
        JackpotContribution lastContribution = mock(JackpotContribution.class);
        when(lastContribution.getCurrentJackpotAmount()).thenReturn(previousPool);

        // 1. Mock Last Reward lookup and Last Contribution lookup
        when(rewardRepository.findTopByJackpotIdOrderByCreatedAtDesc(JACKPOT_ID)).thenReturn(Optional.empty());
        when(contributionRepository.findTopByJackpotIdOrderByCreatedAtDesc(JACKPOT_ID)).thenReturn(Optional.of(lastContribution));

        // 2. Calculate expected values
        BigDecimal expectedContribution = new BigDecimal("0.10"); // 5% of 2.00
        BigDecimal poolAfterContribution = new BigDecimal("500.10"); // 500.00 + 0.10

        // 3. Mock Contribution
        when(contributionStrategy.calculate(BET_AMOUNT, previousPool, config))
                .thenReturn(expectedContribution);

        // 4. Mock Win Chance & Randomizer (WIN)
        when(rewardStrategy.calculateWinChance(poolAfterContribution, config))
                .thenReturn(WIN_CHANCE);
        when(randomizerService.nextDouble(100.0)).thenReturn(9.99); // WIN

        // 5. Build the expected contribution object (saved with poolAfterContribution)
        JackpotContribution expectedContributionRecord = JackpotContribution.builder()
                .betId(BET_ID)
                .userId(USER_ID)
                .jackpotId(JACKPOT_ID)
                .stakeAmount(BET_AMOUNT)
                .contributionAmount(expectedContribution)
                .currentJackpotAmount(poolAfterContribution)
                .createdAt(NOW)
                .build();

        // 6. Build the expected reward object (payout is the full pool amount)
        JackpotReward expectedRewardRecord = JackpotReward.builder()
                .betId(BET_ID)
                .userId(USER_ID)
                .jackpotId(JACKPOT_ID)
                .jackpotRewardAmount(poolAfterContribution)
                .createdAt(NOW)
                .build();

        // ACT
        jackpotService.processEvent(event);

        // ASSERT
        // Verify both contribution and reward were saved with the expected objects
        verify(contributionRepository, times(1)).save(expectedContributionRecord);
        verify(rewardRepository, times(1)).save(expectedRewardRecord);
    }

    /**
     * Test case 4: Evaluate a winning bet.
     */
    @Test
    void evaluateReward_foundReward_returnsWIN() {
        // ARRANGE
        BigDecimal rewardAmount = new BigDecimal("500.10");
        JackpotReward reward = JackpotReward.builder()
                .betId(BET_ID)
                .jackpotId(JACKPOT_ID)
                .jackpotRewardAmount(rewardAmount)
                .build();

        when(rewardRepository.findByBetId(BET_ID)).thenReturn(Optional.of(reward));

        // ACT
        RewardResponse response = jackpotService.evaluateReward(BET_ID);

        // ASSERT
        assertEquals(RewardResponse.WinStatusEnum.WIN, response.getWinStatus());
        assertEquals(rewardAmount, response.getRewardAmount());
        assertEquals(JACKPOT_ID, response.getJackpotId());
        verify(contributionRepository, never()).findByBetId(BET_ID);
    }

    /**
     * Test case 5: Evaluate a losing bet (processed, but no reward).
     */
    @Test
    void evaluateReward_foundContributionNoReward_returnsLOSS() {
        // ARRANGE
        JackpotContribution contribution = JackpotContribution.builder()
                .betId(BET_ID)
                .jackpotId(JACKPOT_ID)
                .build();

        when(rewardRepository.findByBetId(BET_ID)).thenReturn(Optional.empty());
        when(contributionRepository.findByBetId(BET_ID)).thenReturn(Optional.of(contribution));

        // ACT
        RewardResponse response = jackpotService.evaluateReward(BET_ID);

        // ASSERT
        assertEquals(RewardResponse.WinStatusEnum.LOSS, response.getWinStatus());
        assertEquals(new BigDecimal("0.00"), response.getRewardAmount());
        assertEquals(JACKPOT_ID, response.getJackpotId());
    }

    /**
     * Test case 6: Evaluate an unknown bet.
     */
    @Test
    void evaluateReward_notFound_throwsException() {
        // ARRANGE
        when(rewardRepository.findByBetId(BET_ID)).thenReturn(Optional.empty());
        when(contributionRepository.findByBetId(BET_ID)).thenReturn(Optional.empty());

        // ACT & ASSERT
        Exception exception = assertThrows(IllegalArgumentException.class, () -> jackpotService.evaluateReward(BET_ID));

        assertTrue(exception.getMessage().contains("Bet ID has not been processed yet or does not exist."));
    }
}