package com.example.cartservice.controller;

import com.example.cartservice.client.ProductClient;
import com.example.cartservice.dto.CartItemRequest;
import com.example.cartservice.dto.ProductDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class CartControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ProductClient productClient;

    @BeforeEach
    public void setup() {
        // Setup default mock response for product client
        Mockito.when(productClient.getProduct(1L))
                .thenReturn(new ProductDto(1L, "iPhone 15", 799.99, "Electronics", 10));
        Mockito.when(productClient.getProduct(2L))
                .thenReturn(new ProductDto(2L, "Sony Headphones", 349.99, "Audio", 0));
    }

    @Test
    public void testGetOrCreateCart_Success() throws Exception {
        UUID testUser = UUID.randomUUID();

        mockMvc.perform(get("/api/v1/cart")
                        .header("X-User-Id", testUser.toString())
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.message").value("Active cart retrieved"))
                .andExpect(jsonPath("$.data.userId").value(testUser.toString()))
                .andExpect(jsonPath("$.data.items").isEmpty())
                .andExpect(jsonPath("$.data.aggregateTotal").value(0.00));
    }

    @Test
    public void testAddItemToCart_Success() throws Exception {
        UUID testUser = UUID.randomUUID();
        CartItemRequest request = new CartItemRequest(1L, 2); // 2 of iPhone 15

        mockMvc.perform(post("/api/v1/cart/items")
                        .header("X-User-Id", testUser.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.message").value("Item added to cart successfully"))
                .andExpect(jsonPath("$.data.userId").value(testUser.toString()))
                .andExpect(jsonPath("$.data.items[0].productId").value(1))
                .andExpect(jsonPath("$.data.items[0].quantity").value(2))
                .andExpect(jsonPath("$.data.items[0].productName").value("iPhone 15"))
                .andExpect(jsonPath("$.data.items[0].price").value(799.99))
                .andExpect(jsonPath("$.data.items[0].itemTotal").value(1599.98))
                .andExpect(jsonPath("$.data.aggregateTotal").value(1599.98));
    }

    @Test
    public void testAddItemToCart_InsufficientStock() throws Exception {
        UUID testUser = UUID.randomUUID();
        CartItemRequest request = new CartItemRequest(2L, 1); // 1 of Sony Headphones (available: 0)

        mockMvc.perform(post("/api/v1/cart/items")
                        .header("X-User-Id", testUser.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value("error"))
                .andExpect(jsonPath("$.message").value("Insufficient stock. Available: 0, Requested: 1"));
    }

    @Test
    public void testAddItemToCart_InvalidQuantity() throws Exception {
        UUID testUser = UUID.randomUUID();
        CartItemRequest request = new CartItemRequest(1L, 0); // Invalid quantity

        mockMvc.perform(post("/api/v1/cart/items")
                        .header("X-User-Id", testUser.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("error"))
                .andExpect(jsonPath("$.message").value("Quantity must be greater than zero"));
    }
}
