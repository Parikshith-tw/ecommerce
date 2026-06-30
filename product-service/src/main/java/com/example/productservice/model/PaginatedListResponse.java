package com.example.productservice.model;

import java.util.List;

public record PaginatedListResponse<T>(
    List<T> content,
    int page,
    int size,
    long totalElements
) {}