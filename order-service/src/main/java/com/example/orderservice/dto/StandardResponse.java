package com.example.orderservice.dto;

public record StandardResponse<T>(
    String status,
    String message,
    T data
) {}
