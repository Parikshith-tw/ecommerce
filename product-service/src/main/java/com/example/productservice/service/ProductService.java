package com.example.productservice.service;

import com.example.productservice.model.PaginatedListResponse;
import com.example.productservice.model.Product;
import com.example.productservice.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public PaginatedListResponse<Product> getProducts(String search, String category, int page, int size) {
        int pageIndex = Math.max(0, page - 1);
        Pageable pageable = PageRequest.of(pageIndex, size);
        Page<Product> productPage = productRepository.findProducts(search, category, pageable);
        return new PaginatedListResponse<>(
                productPage.getContent(),
                page,
                size,
                productPage.getTotalElements()
        );
    }

    public Product getProductById(Long id) {
        return productRepository.findById(id).orElse(null);
    }

    public Product addProduct(Product product) {
        if (product.getName() == null || product.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Product name cannot be empty");
        }
        if (product.getPrice() < 0) {
            throw new IllegalArgumentException("Product price cannot be negative");
        }
        if (product.getInventoryCount() < 0) {
            throw new IllegalArgumentException("Product inventory count cannot be negative");
        }
        product.setId(null); // Ensure database auto-generates the ID
        return productRepository.save(product);
    }
}
