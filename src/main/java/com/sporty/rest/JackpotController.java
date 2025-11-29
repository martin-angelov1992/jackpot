package com.sporty.rest;

import com.sporty.jackpot.service.JackpotService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import com.jackpot.api.JackpotApi;
import com.jackpot.model.generated.RewardResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * REST Controller implementing the generated JackpotApi interface (contract-first).
 */
@RestController
@RequiredArgsConstructor
@Slf4j
public class JackpotController implements JackpotApi {

    private final JackpotService jackpotService;

    /**
     * API endpoint to evaluate if a bet won a jackpot reward by querying the
     * result determined during asynchronous processing.
     * @param betId The ID of the previously published and processed bet.
     * @return RewardResponse containing the win status and reward amount.
     */
    @Override
    public ResponseEntity<RewardResponse> evaluateReward(String betId) {
        log.debug("Received request to evaluate reward for bet ID: {}", betId);

        try {
            // This call is now a safe, read-only query that checks the pre-determined result.
            RewardResponse response = jackpotService.evaluateReward(betId);
            log.info("Reward evaluation query successful for bet {}. Status: {}", betId, response.getWinStatus());
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            // Thrown if the bet is not found in the BetEvaluationStatus repository
            log.warn("Reward evaluation query failed for Bet ID {}: {}", betId, e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        } catch (Exception e) {
            log.error("An unexpected error occurred during reward evaluation for Bet ID {}.", betId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}