package com.sporty.rest;

import com.jackpot.api.BetApi;
import com.jackpot.model.generated.BetRequest;
import com.sporty.bet.service.BetService;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@AllArgsConstructor
@RestController
public class BetController implements BetApi {
    private final BetService betService;
    /**
     * API endpoint to publish a bet to the simulated Kafka topic.
     * This triggers the asynchronous contribution logic.
     * @param request The bet details.
     * @return 202 ACCEPTED status.
     */
    public ResponseEntity<String> publishBet(@RequestBody BetRequest request) {
        betService.publishNewBet(request); // This call is non-blocking (asynchronous send)
        return new ResponseEntity<>("Bet published to Kafka", HttpStatus.ACCEPTED);
    }
}
