package com.example.demo.order.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderItemRes(UUID productId,
                           String productName,
                           int qty,
                           BigDecimal unitPrice,
                           BigDecimal subtotal) {
}
