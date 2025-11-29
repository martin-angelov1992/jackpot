package com.sporty.bet.mapper;

import java.time.LocalDateTime;
import java.util.UUID;

import com.jackpot.model.generated.BetRequest;
import com.sporty.bet.kafka.event.BetPlacedEvent;
import org.springframework.stereotype.Component;


/**
 * Utility class to map between different DTOs, decoupling the REST contract
 * (BetRequest) from the Kafka event contract (BetPlacedEvent).
 */
@Component
public class BetMapper {

    /**
     * Converts the API request DTO into the immutable Kafka event DTO.
     * @param request The incoming BetRequest from the REST API.
     * @return The BetPlacedEvent ready for publication.
     */
    public BetPlacedEvent toBetPlacedEvent(BetRequest request) {
        return BetPlacedEvent.builder()
                .timestamp(LocalDateTime.now())
                .betId(request.getBetId())
                .userId(request.getUserId())
                .jackpotId(request.getJackpotId())
                .betAmount(request.getBetAmount())
                .build();
    }
}