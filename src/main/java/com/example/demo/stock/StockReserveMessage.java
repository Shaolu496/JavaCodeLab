package com.example.demo.stock;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record StockReserveMessage(UUID orderId, List<StockReserveLine> lines, String requestId, Instant createdAt) {
    public static record StockReserveLine(UUID productId, int qty) { }
}
