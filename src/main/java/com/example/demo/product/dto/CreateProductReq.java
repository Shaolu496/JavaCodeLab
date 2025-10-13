package com.example.demo.product.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateProductReq(
        @NotBlank
        @Size(max = 64)
        String sku,

        @NotBlank
        @Size(max=255)
        String name,

        @NotNull
        @DecimalMin(value = "0.0",inclusive = true)
        BigDecimal price
) {}
