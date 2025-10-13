package com.example.demo.order.dto;

import jakarta.validation.constraints.NotBlank;

public record ApplyCouponReq(@NotBlank String code) {
}
