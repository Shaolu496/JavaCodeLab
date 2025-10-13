package com.example.demo.order.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record CreateOrderReq(@NotNull List<Item> items) {
    public record Item(@NotNull UUID productId, @Min(1) int qty) {}
}
