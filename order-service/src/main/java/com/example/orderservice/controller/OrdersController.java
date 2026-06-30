package com.example.orderservice.controller;

import com.example.orderservice.dto.OrderRequest;
import com.example.orderservice.dto.OrderResponse;
import com.example.orderservice.dto.OrderTrackingResponse;
import com.example.orderservice.dto.StandardResponse;
import com.example.orderservice.service.OrderService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
@Tag(name = "Orders", description = "Order management and tracking APIs")
public class OrdersController {

    private final OrderService orderService;

    public OrdersController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping(consumes = "application/json", produces = "application/json")
    public ResponseEntity<StandardResponse<OrderResponse>> createOrder(@RequestBody OrderRequest request) {
        try {
            OrderResponse response = orderService.createOrder(request);
            return ResponseEntity.status(201).body(
                    new StandardResponse<>("success", "Order placed successfully", response)
            );
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(400).body(
                    new StandardResponse<>("error", e.getMessage(), null)
            );
        }
    }

    @GetMapping(value = "/{id}/track", produces = "application/json")
    public ResponseEntity<StandardResponse<OrderTrackingResponse>> getOrderTracking(@PathVariable UUID id) {
        OrderTrackingResponse tracking = orderService.getOrderTracking(id);
        if (tracking == null) {
            return ResponseEntity.status(404).body(
                    new StandardResponse<>("error", "Order not found", null)
            );
        }
        return ResponseEntity.ok(
                new StandardResponse<>("success", "Order tracking details retrieved", tracking)
        );
    }

    @GetMapping(value = "/{id}", produces = "application/json")
    public ResponseEntity<StandardResponse<OrderResponse>> getOrderById(@PathVariable UUID id) {
        OrderResponse response = orderService.getOrderById(id);
        if (response == null) {
            return ResponseEntity.status(404).body(
                    new StandardResponse<>("error", "Order not found", null)
            );
        }
        return ResponseEntity.ok(
                new StandardResponse<>("success", "Order details retrieved", response)
        );
    }
}
