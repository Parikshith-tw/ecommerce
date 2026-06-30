package com.example.orderservice.event;

import java.util.UUID;

public record InventoryReservationFailedEvent(
    UUID eventId,
    UUID orderId,
    String reason
) {}
