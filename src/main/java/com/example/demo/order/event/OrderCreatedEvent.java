package com.example.demo.order.event;

import java.util.UUID;

public record OrderCreatedEvent(UUID orderId, UUID userId, Double totalAmount) { }

