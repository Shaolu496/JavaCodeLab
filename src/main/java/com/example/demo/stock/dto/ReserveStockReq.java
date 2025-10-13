package com.example.demo.stock.dto;

import jakarta.validation.constraints.Min;

public record ReserveStockReq(@Min(1) int qty) {
}
