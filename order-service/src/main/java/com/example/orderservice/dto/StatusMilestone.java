package com.example.orderservice.dto;

import java.time.LocalDateTime;

public record StatusMilestone(
    String status,
    LocalDateTime changedAt,
    String comment
) {}
