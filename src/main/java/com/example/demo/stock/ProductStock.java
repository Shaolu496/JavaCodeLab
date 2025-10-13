package com.example.demo.stock;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table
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

    public UUID getProductId() {
        return productId;
    }

    public int getOnHand() {
        return onHand;
    }

    public int getAllocated() {
        return allocated;
    }

    public int getVersion() {
        return version;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setProductId(UUID id) {
        this.productId = id;
    }

    public void setOnHand(int onHand) {
        this.onHand = onHand;
    }

    public void setAllocated(int allocated) {
        this.allocated = allocated;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public int getAvailable() {
        return onHand - allocated;
    }
}
