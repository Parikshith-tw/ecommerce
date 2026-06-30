package com.example.orderservice.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record OrderTrackingResponse(
    UUID orderId,
    String currentStatus,
    LocalDateTime lastUpdated,
    List<StatusMilestone> milestones
) {}
