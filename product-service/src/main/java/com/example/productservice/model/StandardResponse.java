package com.example.productservice.model;

public record StandardResponse<T>(
    String status,
    String message,
    T data
) {}