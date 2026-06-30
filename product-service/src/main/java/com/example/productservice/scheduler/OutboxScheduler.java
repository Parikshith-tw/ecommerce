package com.example.productservice.scheduler;

import com.example.productservice.model.Outbox;
import com.example.productservice.repository.OutboxRepository;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class OutboxScheduler {

    private final OutboxRepository outboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    private static final String TOPIC = "product-events";

    public OutboxScheduler(OutboxRepository outboxRepository, KafkaTemplate<String, String> kafkaTemplate) {
        this.outboxRepository = outboxRepository;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Scheduled(fixedDelay = 1000)
    @Transactional
    public void publishEvents() {
        List<Outbox> unprocessedEvents = outboxRepository.findByProcessedFalseOrderByCreatedAtAsc();
        for (Outbox event : unprocessedEvents) {
            try {
                // Wait synchronously to ensure at-least-once delivery (transactional safety)
                kafkaTemplate.send(TOPIC, event.getAggregateId(), event.getPayload()).get();
                event.setProcessed(true);
                outboxRepository.save(event);
            } catch (Exception e) {
                System.err.println("Failed to publish outbox event: " + event.getId() + " - " + e.getMessage());
            }
        }
    }
}
