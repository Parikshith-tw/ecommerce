package com.example.cartservice.dto;

public record ProductDto(
    Long id,
    String name,
    double price,
    String category,
    int inventoryCount
) {}
