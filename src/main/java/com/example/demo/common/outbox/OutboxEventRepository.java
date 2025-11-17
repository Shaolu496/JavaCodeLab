package com.example.demo.common.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, String> {
    List<OutboxEvent> findByStatus(OutboxEvent.Status status);

    @Modifying
    @Transactional
    @Query("update OutboxEvent e set e.status = ?2, e.sentAt = CURRENT_TIMESTAMP where e.id = ?1")
    void markSent(String id, OutboxEvent.Status status);
}

