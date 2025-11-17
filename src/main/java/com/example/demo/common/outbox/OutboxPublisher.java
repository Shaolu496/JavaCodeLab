package com.example.demo.common.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Publisher that schedules publishing of already-persisted OutboxEvent after transaction commit.
 */
@Component
public class OutboxPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;
    private final OutboxEventRepository outboxRepo;

    public OutboxPublisher(RabbitTemplate rabbitTemplate, ObjectMapper objectMapper, OutboxEventRepository outboxRepo) {
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
        this.outboxRepo = outboxRepo;
    }

    /**
     * Schedule publishing after current transaction commits. The OutboxEvent should already be persisted.
     */
    public void publishAfterCommit(OutboxEvent event, String exchange, String routingKey) {
        AtomicReference<OutboxEvent> evRef = new AtomicReference<>(event);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                OutboxEvent current = evRef.get();
                try {
                    rabbitTemplate.convertAndSend(exchange, routingKey, current.getPayload());
                    outboxRepo.markSent(current.getId(), OutboxEvent.Status.SENT);
                } catch (Exception ex) {
                    current.setRetries(current.getRetries() + 1);
                    current.setStatus(OutboxEvent.Status.FAILED);
                    outboxRepo.save(current);
                }
            }
        });
    }
}

