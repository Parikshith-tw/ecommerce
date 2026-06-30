package com.example.cartservice.dto;

public record CartItemRequest(
    Long productId,
    Integer quantity
) {}
