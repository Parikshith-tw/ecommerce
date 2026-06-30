package com.example.orderservice.dto;

import java.math.BigDecimal;

public record OrderItemRequest(
    Long productId,
    Integer quantity,
    BigDecimal price
) {}
