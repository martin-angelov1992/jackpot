package com.sporty.bet.kafka.service;
import com.sporty.bet.kafka.event.BetPlacedEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j; // New Import

@Service
@RequiredArgsConstructor
@Slf4j // New Annotation
public class KafkaProducerService {
    private static final String TOPIC_NAME = "jackpot-bets";
    private final KafkaTemplate<String, BetPlacedEvent> kafkaTemplate;

    public void publishBet(final BetPlacedEvent betPlacedEvent) {
        log.info("Publishing bet with ID: {}", betPlacedEvent.getBetId()); // Updated logging
        kafkaTemplate.send(TOPIC_NAME, betPlacedEvent.getBetId(), betPlacedEvent);
    }
}