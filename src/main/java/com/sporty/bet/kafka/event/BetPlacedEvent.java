package com.sporty.bet.kafka.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Event DTO representing a successful bet that has been placed.
 * This is the immutable contract used for Kafka messaging (Event Contract).
 * It is decoupled from the REST layer's BetRequest DTO.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BetPlacedEvent {
    private LocalDateTime timestamp;

    private String betId;
    private String userId;
    private String jackpotId;
    private BigDecimal betAmount;
}