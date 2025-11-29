package com.sporty.jackpot.contribution.data.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import com.sporty.jackpot.contribution.data.entity.JackpotContribution;
import org.springframework.dao.DataAccessException;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA Repository for the JackpotContribution entity.
 * Provides basic CRUD operations and custom finder methods.
 */
@Repository
public interface JackpotContributionRepository extends JpaRepository<JackpotContribution, Long> {

    /**
     * Finds a JackpotContribution record associated with a specific bet ID.
     * This is used by the JackpotService to confirm if a bet has been processed
     * and contributed to the pool (even if the bet was a loss).
     * @param betId The unique identifier of the bet placed.
     * @return An Optional containing the JackpotContribution if found, or empty otherwise.
     */
    Optional<JackpotContribution> findByBetId(String betId);


    /**
     * Finds the most recent JackpotContribution for a given jackpot pool
     * that occurred *after* a specific cutoff time.
     *
     * This is useful for finding the first bet that was placed after a jackpot
     * was won, or for tracking recent activity.
     *
     * The method uses the following Spring Data JPA keywords:
     * - Top: Limits the result to 1.
     * - ByJackpotId: Filters the results by the jackpotId field.
     * - AndContributionTimeAfter: Filters the results to include only records
     * where the 'contributionTime' is after the provided time.
     * - OrderByContributionTimeDesc: Orders the results by 'contributionTime'
     * in descending order (newest first) to ensure 'Top' picks the latest one.
     *
     * @param jackpotId The ID of the jackpot pool (e.g., "SPORTS", "CASINO").
     * @param contributionTime The cutoff date/time; only contributions after this time are considered.
     * @return An Optional containing the latest matching JackpotContribution, or empty if none found.
     */
    Optional<JackpotContribution> findTopByJackpotIdAndCreatedAtAfterOrderByCreatedAtDesc(
            String jackpotId,
            LocalDateTime contributionTime
    );

    /**
     * Finds the single latest JackpotContribution for a given jackpot ID,
     * ordered by contribution time in descending order.
     *
     * @param jackpotId The ID of the jackpot pool.
     * @return An Optional containing the most recent contribution (the last bet) made to this jackpot.
     */
    Optional<JackpotContribution> findTopByJackpotIdOrderByCreatedAtDesc(String jackpotId);
}