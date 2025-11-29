package com.sporty.bet.service;

import com.sporty.bet.kafka.event.BetPlacedEvent;
import com.sporty.bet.kafka.service.KafkaProducerService;
import com.sporty.bet.mapper.BetMapper;
import org.springframework.stereotype.Service;

import com.jackpot.model.generated.BetRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Service layer responsible for orchestrating the bet placement process.
 * This includes validation (in a real app), mapping the REST DTO to the Kafka Event DTO,
 * and publishing the decoupled event.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BetService {

    // Dependency for mapping the external BetRequest to the internal BetPlacedEvent
    private final BetMapper betMapper;

    // Dependency on the real Kafka Producer Service (updated from BetProducer)
    private final KafkaProducerService kafkaProducerService;

    /**
     * Publishes the BetRequest data to Kafka as a decoupled BetPlacedEvent.
     * @param request The external BetRequest model object (API Contract).
     */
    public void publishNewBet(BetRequest request) {
        log.info("Processing Bet {} for Kafka publishing.", request.getBetId());

        // 1. Map the REST DTO (BetRequest) to the Kafka Event DTO (BetPlacedEvent)
        BetPlacedEvent event = betMapper.toBetPlacedEvent(request);

        try {
            // 2. Publish the decoupled event
            kafkaProducerService.publishBet(event);
            log.debug("Bet Event {} successfully sent to Kafka.", event.getTimestamp());
        } catch (Exception e) {
            log.error("Failed to publish Bet Event to Kafka. Payload: {}", event, e);
            // Handle failure scenario (e.g., dead letter queue, retry mechanism)
        }
    }
}