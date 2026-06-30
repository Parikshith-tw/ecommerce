package com.example.cartservice.client;

import com.example.cartservice.dto.ProductDto;
import com.example.cartservice.dto.StandardResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ProductClient {

    private final RestClient restClient;

    public ProductClient(@Value("${services.product-service.url}") String productServiceUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(productServiceUrl)
                .build();
    }

    @io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker(name = "productService", fallbackMethod = "getProductFallback")
    @io.github.resilience4j.retry.annotation.Retry(name = "productService")
    public ProductDto getProduct(Long productId) {
        StandardResponse<ProductDto> response = restClient.get()
                .uri("/api/v1/products/{id}", productId)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, (req, res) -> {
                    throw new IllegalArgumentException("Product with ID " + productId + " not found");
                })
                .body(new ParameterizedTypeReference<StandardResponse<ProductDto>>() {});
        
        if (response != null) {
            return response.data();
        }
        return null;
    }

    public ProductDto getProductFallback(Long productId, Throwable throwable) {
        System.err.println("Circuit Breaker triggered fallback for product ID: " + productId + ". Error: " + throwable.getMessage());
        // Graceful degradation: return a mock product with inventoryCount = 0 so checkout/cart handles it gracefully
        return new ProductDto(productId, "Fallback Product", 0.00, "Fallback", 0);
    }
}
