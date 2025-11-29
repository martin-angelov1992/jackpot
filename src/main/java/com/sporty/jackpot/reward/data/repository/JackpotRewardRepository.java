package com.sporty.jackpot.reward.data.repository;

import java.util.Optional;

import com.sporty.jackpot.reward.data.entity.JackpotReward;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA Repository for the JackpotReward entity.
 * Provides basic CRUD operations and custom finder methods.
 */
@Repository
public interface JackpotRewardRepository extends JpaRepository<JackpotReward, Long> {

    /**
     * Finds a JackpotReward record associated with a specific bet ID.
     * This method is crucial for the synchronous API call in JackpotService.evaluateReward,
     * which checks if the bet resulted in a win (i.e., if a reward record exists).
     * * @param betId The unique identifier of the bet placed.
     * @return An Optional containing the JackpotReward if found, or empty otherwise.
     */
    Optional<JackpotReward> findByBetId(String betId);

    /**
     * Finds the most recently awarded jackpot reward for a specific jackpot pool.
     *
     * This method uses the following Spring Data JPA keywords:
     * - Top: Limits the result to 1.
     * - ByJackpotId: Filters the results by the jackpotId field.
     * - OrderByRewardTimeDesc: Orders the results by the 'rewardTime' field in descending order (newest first).
     *
     * @param jackpotId The ID of the jackpot pool (e.g., "SPORTS", "CASINO").
     * @return An Optional containing the latest JackpotReward, or empty if none has been awarded.
     */
    Optional<JackpotReward> findTopByJackpotIdOrderByCreatedAtDesc(String jackpotId);
}