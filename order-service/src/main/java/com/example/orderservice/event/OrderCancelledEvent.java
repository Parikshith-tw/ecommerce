package com.example.orderservice.event;

import java.util.List;
import java.util.UUID;

public record OrderCancelledEvent(
    UUID eventId,
    UUID orderId,
    List<OrderItemEvent> items
) {}
