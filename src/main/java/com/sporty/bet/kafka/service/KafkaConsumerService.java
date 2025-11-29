package com.sporty.bet.kafka.service;

import com.sporty.bet.kafka.event.BetPlacedEvent;
import com.sporty.jackpot.service.JackpotService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaConsumerService {
    private final JackpotService jackpotService;

    @KafkaListener(topics = "jackpot-bets", groupId = "jackpot_group")
    public void listenForBet(BetPlacedEvent betPlacedEvent, Acknowledgment ack) {
        try {
            log.info("Received bet {} for processing.", betPlacedEvent.getBetId());
            jackpotService.processEvent(betPlacedEvent);
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Error processing bet {} on Kafka topic: {}", betPlacedEvent.getBetId(), e.getMessage(), e);
            // Acknowledge even on failure to avoid reprocessing the same corrupt message indefinitely
            ack.acknowledge();
        }
    }
}