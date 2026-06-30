package com.example.productservice.event;

import java.math.BigDecimal;

public record OrderItemEvent(
    Long productId,
    Integer quantity,
    BigDecimal price
) {}
