package com.example.demo.order.dto;

import java.util.UUID;

public record CancelOrderRes(UUID id,
                             String status) {
}
