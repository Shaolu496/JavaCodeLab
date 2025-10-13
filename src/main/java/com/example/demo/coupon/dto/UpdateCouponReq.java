package com.example.demo.coupon.dto;

import com.example.demo.coupon.CouponType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

public record UpdateCouponReq(
        @NotBlank @Size(max = 64) String code,
        @NotNull CouponType type,
        @NotNull @DecimalMin(value = "0.0", inclusive = true) BigDecimal value,
        @NotNull Boolean active,
        BigDecimal minAmount,
        Instant validFrom,
        Instant validTo
        ) {
}
