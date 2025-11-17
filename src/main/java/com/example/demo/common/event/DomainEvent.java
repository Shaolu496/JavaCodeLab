// New base event class for shared domain/integration events
package com.example.demo.common.event;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

/**
 * Base class for domain/integration events shared across bounded contexts.
 * Keep payloads small and serializable to JSON.
 */
public abstract class DomainEvent {
    private final String id = UUID.randomUUID().toString();
    private final OffsetDateTime occurredAt = OffsetDateTime.now(ZoneOffset.UTC);

    public String getId() { return id; }
    public OffsetDateTime getOccurredAt() { return occurredAt; }
    public abstract String getType();
}

