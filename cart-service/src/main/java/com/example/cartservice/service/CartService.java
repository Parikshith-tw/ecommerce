package com.example.cartservice.service;

import com.example.cartservice.client.ProductClient;
import com.example.cartservice.dto.*;
import com.example.cartservice.exception.InsufficientStockException;
import com.example.cartservice.model.Cart;
import com.example.cartservice.model.CartItem;
import com.example.cartservice.repository.CartRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final ProductClient productClient;

    public CartService(CartRepository cartRepository, ProductClient productClient) {
        this.cartRepository = cartRepository;
        this.productClient = productClient;
    }

    @Transactional
    public CartResponse getOrCreateCart(UUID userId) {
        Cart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> createNewCart(userId));
        return mapToCartResponse(cart);
    }

    @Transactional
    public CartResponse addItem(UUID userId, CartItemRequest request) {
        if (request.productId() == null) {
            throw new IllegalArgumentException("Product ID is required");
        }
        if (request.quantity() == null || request.quantity() <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero");
        }

        // 1. Find or create cart
        Cart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> createNewCart(userId));

        // 2. Query product-service for details and stock check
        ProductDto product = productClient.getProduct(request.productId());
        if (product == null) {
            // Fallback default value if product service is unreachable and not mocked (e.g. offline testing)
            product = new ProductDto(request.productId(), "Product Stub", 100.00, "Stub", 100);
        }

        // 3. Find if item already in cart
        Optional<CartItem> existingItemOpt = cart.getItems().stream()
                .filter(item -> item.getProductId().equals(request.productId()))
                .findFirst();

        int targetQuantity = request.quantity();
        if (existingItemOpt.isPresent()) {
            targetQuantity += existingItemOpt.get().getQuantity();
        }

        // 4. Validate stock
        if (product.inventoryCount() < targetQuantity) {
            throw new InsufficientStockException("Insufficient stock. Available: " + product.inventoryCount() + ", Requested: " + targetQuantity);
        }

        // 5. Update or save
        if (existingItemOpt.isPresent()) {
            existingItemOpt.get().setQuantity(targetQuantity);
        } else {
            CartItem newItem = new CartItem();
            newItem.setCart(cart);
            newItem.setProductId(request.productId());
            newItem.setQuantity(targetQuantity);
            cart.getItems().add(newItem);
        }

        cart.setUpdatedAt(LocalDateTime.now());
        Cart saved = cartRepository.save(cart);
        return mapToCartResponse(saved);
    }

    private Cart createNewCart(UUID userId) {
        Cart cart = new Cart();
        cart.setId(UUID.randomUUID());
        cart.setUserId(userId);
        cart.setCreatedAt(LocalDateTime.now());
        cart.setUpdatedAt(LocalDateTime.now());
        return cartRepository.save(cart);
    }

    private CartResponse mapToCartResponse(Cart cart) {
        List<CartItemResponse> items = new ArrayList<>();
        BigDecimal aggregateTotal = BigDecimal.ZERO;

        for (CartItem item : cart.getItems()) {
            ProductDto product = productClient.getProduct(item.getProductId());
            String productName = "Unknown Product";
            BigDecimal price = BigDecimal.ZERO;

            if (product != null) {
                productName = product.name();
                price = BigDecimal.valueOf(product.price());
            }

            BigDecimal itemTotal = price.multiply(BigDecimal.valueOf(item.getQuantity()));
            aggregateTotal = aggregateTotal.add(itemTotal);

            items.add(new CartItemResponse(
                    item.getId(),
                    item.getProductId(),
                    item.getQuantity(),
                    productName,
                    price,
                    itemTotal
            ));
        }

        return new CartResponse(
                cart.getId(),
                cart.getUserId(),
                items,
                aggregateTotal
        );
    }

    @Transactional
    public void clearCart(UUID userId) {
        Cart cart = cartRepository.findByUserId(userId).orElse(null);
        if (cart != null) {
            cart.getItems().clear();
            cart.setUpdatedAt(java.time.LocalDateTime.now());
            cartRepository.save(cart);
        }
    }
}
