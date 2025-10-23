package com.example.demo.order;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="orders")
@Getter
@Setter
public class Order {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "coupon_id")
    private UUID couponId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status",nullable=false,length=16)
    private OrderStatus orderStatus = OrderStatus.PENDING_RESERVE;

    @Column(name = "items_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal itemsTotal;

    @Column(name = "discount_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal discountTotal = BigDecimal.ZERO;

    @Column(name = "grand_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal grandTotal;

    @Column(name = "coupon_code", length = 64)
    private String couponCode; // 先存字串即可

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "reserve_request_id", length = 128)
    private String reserveRequestId;

    @PrePersist
    void prePersist() {
        if (createdAt == null) createdAt = Instant.now();
        if (discountTotal == null) discountTotal = BigDecimal.ZERO;
    }
}
