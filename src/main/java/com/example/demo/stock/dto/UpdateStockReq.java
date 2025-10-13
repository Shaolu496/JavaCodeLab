package com.example.demo.stock.dto;

import jakarta.validation.constraints.Min;

public record UpdateStockReq(@Min(0) int onHand) {
}
