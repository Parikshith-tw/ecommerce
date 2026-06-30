package com.example.orderservice.dto;

import java.util.List;
import java.util.UUID;

public record OrderRequest(
    UUID shippingAddressId,
    UUID paymentMethodId,
    List<OrderItemRequest> items
) {
    public OrderRequest(UUID shippingAddressId, UUID paymentMethodId) {
        this(shippingAddressId, paymentMethodId, null);
    }
}
