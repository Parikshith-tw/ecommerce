package com.example.cartservice.controller;

import com.example.cartservice.dto.CartItemRequest;
import com.example.cartservice.dto.CartResponse;
import com.example.cartservice.dto.StandardResponse;
import com.example.cartservice.exception.InsufficientStockException;
import com.example.cartservice.service.CartService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/cart")
@Tag(name = "Cart", description = "Cart and shopping cart item management APIs")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping(produces = "application/json")
    public ResponseEntity<StandardResponse<CartResponse>> getCart(
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader
    ) {
        try {
            UUID userId = resolveUserId(userIdHeader);
            CartResponse response = cartService.getOrCreateCart(userId);
            return ResponseEntity.ok(
                    new StandardResponse<>("success", "Active cart retrieved", response)
            );
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(400).body(
                    new StandardResponse<>("error", e.getMessage(), null)
            );
        }
    }

    @PostMapping(value = "/items", consumes = "application/json", produces = "application/json")
    public ResponseEntity<StandardResponse<CartResponse>> addItemToCart(
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader,
            @RequestBody CartItemRequest request
    ) {
        try {
            UUID userId = resolveUserId(userIdHeader);
            CartResponse response = cartService.addItem(userId, request);
            return ResponseEntity.ok(
                    new StandardResponse<>("success", "Item added to cart successfully", response)
            );
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(400).body(
                    new StandardResponse<>("error", e.getMessage(), null)
            );
        } catch (InsufficientStockException e) {
            return ResponseEntity.status(422).body(
                    new StandardResponse<>("error", e.getMessage(), null)
            );
        }
    }

    @DeleteMapping(produces = "application/json")
    public ResponseEntity<StandardResponse<Void>> clearCart(
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader
    ) {
        try {
            UUID userId = resolveUserId(userIdHeader);
            cartService.clearCart(userId);
            return ResponseEntity.ok(
                    new StandardResponse<>("success", "Cart cleared successfully", null)
            );
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(400).body(
                    new StandardResponse<>("error", e.getMessage(), null)
            );
        }
    }

    private UUID resolveUserId(String userIdStr) {
        if (userIdStr == null || userIdStr.trim().isEmpty()) {
            // Default test user UUID to ensure compatibility without authentication layers
            return UUID.fromString("11111111-1111-1111-1111-111111111111");
        }
        try {
            return UUID.fromString(userIdStr);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid X-User-Id header format. Must be a valid UUID.");
        }
    }
}
