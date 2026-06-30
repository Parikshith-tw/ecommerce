package com.example.productservice.event;

import java.util.UUID;

public record InventoryReservedEvent(
    UUID eventId,
    UUID orderId
) {}
