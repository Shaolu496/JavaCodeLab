package com.example.demo.inventory;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table
@Getter
@Setter
public class ProductStock {

    @Id
    @Column(name = "product_id")
    private UUID productId;

    @Column(nullable = false)
    private int onHand;

    @Column(nullable = false)
    private int allocated;

    @Version
    private int version;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void prePersist() {
        updatedAt = Instant.now();
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    public int getAvailable() {
        return onHand - allocated;
    }
}
