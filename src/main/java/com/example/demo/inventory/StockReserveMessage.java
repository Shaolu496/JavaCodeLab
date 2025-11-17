package com.example.demo.inventory;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record StockReserveMessage(UUID orderId, List<StockReserveLine> lines, String requestId, Instant createdAt) {
    public record StockReserveLine(UUID productId, int qty) { }
}
