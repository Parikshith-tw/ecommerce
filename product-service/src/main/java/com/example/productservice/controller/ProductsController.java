package com.example.productservice.controller;

import com.example.productservice.model.PaginatedListResponse;
import com.example.productservice.model.Product;
import com.example.productservice.model.StandardResponse;
import com.example.productservice.service.ProductService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import io.micrometer.core.instrument.MeterRegistry;

@RestController
@RequestMapping("/api/v1/products")
@Tag(name = "Products", description = "Product management APIs")
public class ProductsController {

    private final ProductService productService;
    private final MeterRegistry meterRegistry;

    public ProductsController(ProductService productService, MeterRegistry meterRegistry) {
        this.productService = productService;
        this.meterRegistry = meterRegistry;
    }

    @GetMapping(produces = "application/json")
    public ResponseEntity<PaginatedListResponse<Product>> getProducts(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        PaginatedListResponse<Product> response = productService.getProducts(search, category, page, size);
        return ResponseEntity.ok(response);
    }

    @GetMapping(value = "/{id}", produces = "application/json")
    public ResponseEntity<StandardResponse<Product>> getProductById(@PathVariable Long id) {
        Product product = productService.getProductById(id);

        if (product == null) {
            return ResponseEntity.status(404).body(new StandardResponse<>("error", "Product not found", null));
        }

        // Increment the business metric counter with a tag for the product ID
        meterRegistry.counter("business_product_queries", "product_id", String.valueOf(id)).increment();

        return ResponseEntity.ok(new StandardResponse<>("success", "Product details retrieved", product));
    }

    @GetMapping(value = "/{id}/availability", produces = "application/json")
    public ResponseEntity<StandardResponse<Boolean>> checkAvailability(@PathVariable Long id) {
        Product product = productService.getProductById(id);

        if (product == null) {
            return ResponseEntity.status(404).body(new StandardResponse<>("error", "Product not found", false));
        }

        boolean isAvailable = product.getInventoryCount() > 0;
        String message = isAvailable ? "Product is in stock" : "Product is out of stock";

        return ResponseEntity.ok(new StandardResponse<>("success", message, isAvailable));
    }

    @PostMapping(consumes = "application/json", produces = "application/json")
    public ResponseEntity<StandardResponse<Product>> createProduct(@RequestBody Product product) {
        try {
            Product created = productService.addProduct(product);
            return ResponseEntity.status(201).body(new StandardResponse<>("success", "Product created successfully", created));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(400).body(new StandardResponse<>("error", e.getMessage(), null));
        }
    }
}