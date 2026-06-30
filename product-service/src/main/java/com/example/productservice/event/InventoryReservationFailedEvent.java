package com.example.productservice.event;

import java.util.UUID;

public record InventoryReservationFailedEvent(
    UUID eventId,
    UUID orderId,
    String reason
) {}
