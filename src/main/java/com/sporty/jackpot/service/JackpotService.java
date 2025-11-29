package com.sporty.jackpot.service;

import com.jackpot.model.generated.RewardResponse;
import com.sporty.bet.kafka.event.BetPlacedEvent;
import com.sporty.jackpot.config.JackpotConfig;
import com.sporty.jackpot.config.JackpotProperties;
import com.sporty.jackpot.contribution.data.entity.JackpotContribution;
import com.sporty.jackpot.contribution.data.repository.JackpotContributionRepository;
import com.sporty.jackpot.contribution.factory.ContributionStrategyFactory;
import com.sporty.jackpot.contribution.factory.strategy.IContributionStrategy;
import com.sporty.jackpot.reward.data.entity.JackpotReward;
import com.sporty.jackpot.reward.data.repository.JackpotRewardRepository;
import com.sporty.jackpot.reward.factory.RewardStrategyFactory;
import com.sporty.jackpot.reward.factory.strategy.IRewardStrategy;
import com.sporty.randomizer.service.RandomizerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Core service for processing a placed bet event (asynchronously) and evaluating rewards (synchronously).
 * This service is responsible for pool update (contribution) and reward calculation (chance).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class JackpotService {

    private final JackpotProperties jackpotProperties;
    private final JackpotContributionRepository contributionRepository;
    private final JackpotRewardRepository rewardRepository;

    private final ContributionStrategyFactory contributionStrategyFactory;
    private final RewardStrategyFactory rewardStrategyFactory;

    private final RandomizerService randomizerService;

    // Map to hold unique locks for each jackpot ID, ensuring concurrent events
    // update the shared pool value atomically for that specific jackpot.
    private final Map<String, Object> jackpotLocks = new ConcurrentHashMap<>();

    // Fixed scale for all currency calculations
    private static final int CURRENCY_SCALE = 2;

    /**
     * Asynchronously processes a bet event received from the Kafka topic.
     * @param event The immutable BetPlacedEvent DTO (Kafka Event Contract).
     */
    @Transactional
    public void processEvent(BetPlacedEvent event) {
        log.info("SERVICE: Processing Bet Event ID: {} for Jackpot: {}", event.getBetId(), event.getJackpotId());

        // --- 1. Fetch Jackpot Static Configuration (from in-memory properties) ---
        JackpotConfig config = jackpotProperties.getConfigurationById(event.getJackpotId());

        BigDecimal betAmount = event.getBetAmount();

        // Get or create the unique lock object for this specific jackpot ID.
        Object lock = jackpotLocks.computeIfAbsent(config.getId(), k -> new Object());
        // --- 4. Evaluate Reward Chance ---
        IRewardStrategy rewardStrategy = rewardStrategyFactory.getStrategy(config.getRewardType());

        // --- 3. Calculate Contribution and New Pool Value ---
        IContributionStrategy contributionStrategy =
                contributionStrategyFactory.getStrategy(config.getContributionType());

        // Random roll for win evaluation (random number between 0.0 and 99.99...)
        double randomRoll = randomizerService.nextDouble(100.0);

        synchronized (lock) {
            // --- 2. Retrieve Current Pool Value from last JackpotContribution ---
            Optional<JackpotContribution> lastContributionOpt = getLastContributionToCurrentPool(event.getJackpotId());

            // Use initial value from Jackpot config if no contributions exist yet
            BigDecimal currentPool = lastContributionOpt
                    .map(JackpotContribution::getCurrentJackpotAmount)
                    .orElse(config.getInitialPoolValue())
                    .setScale(CURRENCY_SCALE, RoundingMode.HALF_UP);

            // Contribution calculation is based on the current pool value before this bet.
            BigDecimal contribution = contributionStrategy.calculate(betAmount, currentPool, config);

            // Calculate the pool value *after* contribution, but *before* potential reward payout
            BigDecimal poolAfterContribution = currentPool.add(contribution).setScale(CURRENCY_SCALE, RoundingMode.HALF_UP);

            // Variable Chance Logic: chance increases as pool value increases
            BigDecimal winChance = rewardStrategy.calculateWinChance(poolAfterContribution, config);


            if (randomRoll < winChance.doubleValue()) {
                // --- JACKPOT WINNER ---

                // 4.c. Record the Reward Payout
                rewardRepository.save(JackpotReward.builder()
                        .betId(event.getBetId())
                        .userId(event.getUserId())
                        .jackpotId(config.getId())
                        .jackpotRewardAmount(poolAfterContribution)
                        .createdAt(event.getTimestamp())
                        .build());
                log.info("JACKPOT WINNER! betId: {}. Amount: {}", event.getBetId(), poolAfterContribution);
            } else {
                // No Win - Pool update remains poolAfterContribution
                log.info("SERVICE: Bet {} did not win. Chance was {}% (Rolled {}).",
                        event.getBetId(), winChance.setScale(CURRENCY_SCALE, RoundingMode.HALF_UP), String.format("%.2f", randomRoll));
            }

            // --- 5. Log Contribution (This is the *ONLY* persistent state change for the pool) ---
            contributionRepository.save(JackpotContribution.builder()
                    .betId(event.getBetId())
                    .userId(event.getUserId())
                    .jackpotId(config.getId())
                    .stakeAmount(betAmount)
                    .contributionAmount(contribution)
                    .currentJackpotAmount(poolAfterContribution) // Log the pool *after* this bet/reward
                    .createdAt(event.getTimestamp())
                    .build());

            log.info("SERVICE: Bet {} contributed {} to jackpot {}. Final pool value: {}",
                    event.getBetId(), contribution.setScale(CURRENCY_SCALE, RoundingMode.HALF_UP), config.getId(), poolAfterContribution);

            log.debug("SERVICE: Event {} successfully processed.", event.getBetId());
        }
    }

    /**
     * Looks up the reward status for a given bet ID.
     * This is typically exposed via a REST API endpoint.
     * * @param betId The ID of the bet to check.
     * @return RewardResponse indicating status and amount.
     * @throws IllegalArgumentException if the bet ID has not been processed.
     */
    public RewardResponse evaluateReward(String betId) {
        // 1. Check if a JackpotReward was recorded (WIN)
        Optional<JackpotReward> rewardOptional = rewardRepository.findByBetId(betId);

        if (rewardOptional.isPresent()) {
            JackpotReward reward = rewardOptional.get();
            log.info("Reward found for betId: {}", betId);

            // Using standard constructor, assuming order:
            // betId, rewardAmount, jackpotId, winStatus (winStatus is last)
            return new RewardResponse(
                    betId,
                    reward.getJackpotId(),
                    reward.getJackpotRewardAmount(),
                    RewardResponse.WinStatusEnum.WIN
            );
        }

        // 2. Check if a JackpotContribution was recorded (LOSS or still pending, confirming it was processed)
        Optional<JackpotContribution> contributionOptional = contributionRepository.findByBetId(betId);

        if (contributionOptional.isPresent()) {
            // Bet was processed, but no reward was found -> confirmed LOSS
            JackpotContribution contribution = contributionOptional.get();
            log.info("Contribution found but no reward for betId: {}. Confirmed LOSS.", betId);

            // Using standard constructor, assuming order:
            // betId, rewardAmount, jackpotId, winStatus (winStatus is last)
            return new RewardResponse(
                    betId,
                    contribution.getJackpotId(),
                    BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                    RewardResponse.WinStatusEnum.LOSS
            );
        }

        // 3. Neither found
        log.warn("Bet ID {} was not found in either reward or contribution records. It may be pending processing.", betId);
        throw new IllegalArgumentException("Bet ID has not been processed yet or does not exist.");
    }

    /**
     * Retrieves the most recently awarded jackpot for a given pool ID.
     * Uses the new repository method: findTopByJackpotIdOrderByRewardTimeDesc.
     *
     * @param jackpotId The ID of the jackpot pool.
     * @return An Optional containing the latest JackpotReward.
     */
    private Optional<JackpotReward> getLastAwardedJackpot(String jackpotId) {
        log.info("Fetching last awarded jackpot for pool: {}", jackpotId);
        // Uses JackpotRewardRepository.findTopByJackpotIdOrderByRewardTimeDesc
        return rewardRepository.findTopByJackpotIdOrderByCreatedAtDesc(jackpotId);
    }

    /**
     * Finds the last successful bet (JackpotContribution) that was added to the
     * currently accumulating jackpot pool.
     * This is achieved by:
     * 1. Finding the time the pool was last won (the rewardTime).
     * 2. Finding the single latest JackpotContribution that occurred *after* that win time.
     * If no wins have occurred, it finds the absolute latest contribution.
     *
     * @param jackpotId The ID of the jackpot pool.
     * @return An Optional containing the last JackpotContribution that grew the current pool.
     */
    private Optional<JackpotContribution> getLastContributionToCurrentPool(String jackpotId) {
        // 1. Find the time of the last reward event.
        Optional<JackpotReward> lastRewardOptional = getLastAwardedJackpot(jackpotId);

        // Define the cutoff time. If a reward exists, use its time. Otherwise, use a time far in the past.
        return lastRewardOptional
                .map(lastReward -> contributionRepository
                        .findTopByJackpotIdAndCreatedAtAfterOrderByCreatedAtDesc(jackpotId, lastReward.getCreatedAt()))
                .orElseGet(() -> contributionRepository.findTopByJackpotIdOrderByCreatedAtDesc(jackpotId));
    }
}