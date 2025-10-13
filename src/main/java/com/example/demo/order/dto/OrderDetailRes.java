package com.example.demo.order.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record OrderDetailRes(UUID id,
                             String status,
                             BigDecimal itemsTotal,
                             BigDecimal discountTotal,
                             BigDecimal grandTotal,
                             List<OrderItemRes> items) {
}
