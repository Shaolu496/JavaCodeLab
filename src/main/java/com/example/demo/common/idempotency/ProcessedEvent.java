package com.example.demo.common.idempotency;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

/**
 * Marker entity to record processed integration message ids for idempotency.
 */
@Entity
@Table(name = "processed_event", uniqueConstraints = @UniqueConstraint(columnNames = {"message_id"}))
public class ProcessedEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "message_id", nullable = false)
    private String messageId;

    @Column(name = "processed_at", nullable = false)
    private OffsetDateTime processedAt = OffsetDateTime.now();

    public ProcessedEvent() {}

    public ProcessedEvent(String messageId, OffsetDateTime processedAt) {
        this.messageId = messageId;
        this.processedAt = processedAt;
    }

    // getters/setters
    public Long getId() { return id; }
    public String getMessageId() { return messageId; }
    public void setMessageId(String messageId) { this.messageId = messageId; }
    public OffsetDateTime getProcessedAt() { return processedAt; }
    public void setProcessedAt(OffsetDateTime processedAt) { this.processedAt = processedAt; }
}
