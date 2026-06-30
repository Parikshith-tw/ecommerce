package com.example.orderservice.event;

import java.util.UUID;

public record InventoryReservedEvent(
    UUID eventId,
    UUID orderId
) {}
