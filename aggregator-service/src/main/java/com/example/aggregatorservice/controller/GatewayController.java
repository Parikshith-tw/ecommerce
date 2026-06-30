package com.example.aggregatorservice.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "BFF Gateway", description = "Backend for Frontend Gateway routing requests to downstream microservices")
@io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker(name = "downstreamService", fallbackMethod = "fallbackResponse")
@io.github.resilience4j.retry.annotation.Retry(name = "downstreamService")
public class GatewayController {

    private final RestClient productClient;
    private final RestClient orderClient;
    private final RestClient cartClient;

    public GatewayController(
            RestClient productClient,
            RestClient orderClient,
            RestClient cartClient
    ) {
        this.productClient = productClient;
        this.orderClient = orderClient;
        this.cartClient = cartClient;
    }

    // --- Product Service Proxy Routing ---

    @GetMapping("/products")
    public ResponseEntity<Object> getProducts(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return productClient.get()
                .uri(uriBuilder -> uriBuilder.path("/api/v1/products")
                        .queryParamIfPresent("search", Optional.ofNullable(search))
                        .queryParamIfPresent("category", Optional.ofNullable(category))
                        .queryParam("page", page)
                        .queryParam("size", size)
                        .build())
                .retrieve()
                .toEntity(Object.class);
    }

    @GetMapping("/products/{id}")
    public ResponseEntity<Object> getProductById(@PathVariable Long id) {
        return productClient.get()
                .uri("/api/v1/products/{id}", id)
                .retrieve()
                .toEntity(Object.class);
    }

    @PostMapping("/products")
    public ResponseEntity<Object> createProduct(@RequestBody Object body) {
        return productClient.post()
                .uri("/api/v1/products")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toEntity(Object.class);
    }

    // --- Cart Service Proxy Routing ---

    @GetMapping("/cart")
    public ResponseEntity<Object> getCart(@RequestHeader(value = "X-User-Id", required = false) String userId) {
        RestClient.RequestHeadersSpec<?> spec = cartClient.get().uri("/api/v1/cart");
        if (userId != null) {
            spec = spec.header("X-User-Id", userId);
        }
        return spec.retrieve().toEntity(Object.class);
    }

    @PostMapping("/cart/items")
    public ResponseEntity<Object> addItemToCart(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestBody Object body
    ) {
        RestClient.RequestBodySpec spec = cartClient.post().uri("/api/v1/cart/items");
        if (userId != null) {
            spec = spec.header("X-User-Id", userId);
        }
        return spec.contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toEntity(Object.class);
    }

    @DeleteMapping("/cart")
    public ResponseEntity<Object> clearCart(@RequestHeader(value = "X-User-Id", required = false) String userId) {
        RestClient.RequestHeadersSpec<?> spec = cartClient.delete().uri("/api/v1/cart");
        if (userId != null) {
            spec = spec.header("X-User-Id", userId);
        }
        return spec.retrieve().toEntity(Object.class);
    }

    // --- Order Service Proxy Routing ---

    @PostMapping("/orders")
    public ResponseEntity<Object> createOrder(@RequestBody Object body) {
        return orderClient.post()
                .uri("/api/v1/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toEntity(Object.class);
    }

    @GetMapping("/orders/{id}/track")
    public ResponseEntity<Object> getOrderTracking(@PathVariable UUID id) {
        return orderClient.get()
                .uri("/api/v1/orders/{id}/track", id)
                .retrieve()
                .toEntity(Object.class);
    }

    @GetMapping("/orders/{id}")
    public ResponseEntity<Object> getOrderById(@PathVariable UUID id) {
        return orderClient.get()
                .uri("/api/v1/orders/{id}", id)
                .retrieve()
                .toEntity(Object.class);
    }

    // Fallback response handler for downstream circuit breaker and retries
    public ResponseEntity<Object> fallbackResponse(Throwable throwable) {
        System.err.println("Gateway Circuit Breaker triggered fallback. Error: " + throwable.getMessage());
        return ResponseEntity.status(503).body(
            java.util.Map.of(
                "status", "error",
                "message", "Downstream service is currently unavailable. Please try again later.",
                "details", throwable.getMessage()
            )
        );
    }
}
