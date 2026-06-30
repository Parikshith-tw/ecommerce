package com.example.orderservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
    UUID id,
    UUID shippingAddressId,
    UUID paymentMethodId,
    BigDecimal totalPrice,
    String status,
    LocalDateTime createdAt,
    List<OrderItemResponse> items
) {}
