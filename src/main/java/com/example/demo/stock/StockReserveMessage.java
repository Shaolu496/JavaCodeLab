package com.example.demo.stock;

import java.time.Instant;
import java.util.UUID;

public record StockReserveMessage(UUID orderId, UUID productId, int qty, String requestId, Instant createdAt) { }

