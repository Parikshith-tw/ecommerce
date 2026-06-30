package com.example.cartservice.dto;

import java.math.BigDecimal;

public record CartItemResponse(
    Long id,
    Long productId,
    Integer quantity,
    String productName,
    BigDecimal price,
    BigDecimal itemTotal
) {}
