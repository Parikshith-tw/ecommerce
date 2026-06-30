package com.example.cartservice.dto;

public record StandardResponse<T>(
    String status,
    String message,
    T data
) {}
