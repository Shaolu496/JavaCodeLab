package com.example.demo.inventory.dto;

import jakarta.validation.constraints.Min;

public record UpdateStockReq(@Min(0) int onHand) {
}
