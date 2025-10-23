package com.example.demo.order;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="orders")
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

    public UUID getId() {
        return id;
    }

    public String getReserveRequestId() {
        return reserveRequestId;
    }

    public UUID getCouponId() {
        return couponId;
    }

    public OrderStatus getOrderStatus() {
        return orderStatus;
    }

    public BigDecimal getItemsTotal() {
        return itemsTotal;
    }

    public BigDecimal getDiscountTotal() {
        return discountTotal;
    }

    public BigDecimal getGrandTotal() {
        return grandTotal;
    }

    public String getCouponCode() {
        return couponCode;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public void setCouponId(UUID couponId) {
        this.couponId = couponId;
    }

    public void setOrderStatus(OrderStatus orderStatus) {
        this.orderStatus = orderStatus;
    }

    public void setItemsTotal(BigDecimal itemsTotal) {
        this.itemsTotal = itemsTotal;
    }

    public void setDiscountTotal(BigDecimal discountTotal) {
        this.discountTotal = discountTotal;
    }

    public void setGrandTotal(BigDecimal grandTotal) {
        this.grandTotal = grandTotal;
    }

    public void setCouponCode(String couponCode) {
        this.couponCode = couponCode;
    }

    public void setReserveRequestId(String reserveRequestId) {
        this.reserveRequestId = reserveRequestId;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
