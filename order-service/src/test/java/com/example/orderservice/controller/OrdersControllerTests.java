package com.example.orderservice.controller;

import com.example.orderservice.dto.OrderRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.kafka.test.context.EmbeddedKafka;

@SpringBootTest
@AutoConfigureMockMvc
@EmbeddedKafka(partitions = 1, bootstrapServersProperty = "spring.kafka.bootstrap-servers")
public class OrdersControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    public void testCreateAndTrackOrder_Success() throws Exception {
        UUID shippingAddressId = UUID.randomUUID();
        UUID paymentMethodId = UUID.randomUUID();
        OrderRequest request = new OrderRequest(shippingAddressId, paymentMethodId);

        MvcResult result = mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.message").value("Order placed successfully"))
                .andExpect(jsonPath("$.data.id").isNotEmpty())
                .andExpect(jsonPath("$.data.shippingAddressId").value(shippingAddressId.toString()))
                .andExpect(jsonPath("$.data.totalPrice").value(1719.98)) // (799.99 * 2) + 120.00
                .andReturn();

        // Extract ID to test tracking
        String content = result.getResponse().getContentAsString();
        String orderId = objectMapper.readTree(content).path("data").path("id").asText();

        // Track Order
        mockMvc.perform(get("/api/v1/orders/" + orderId + "/track")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.data.currentStatus").value("PLACED"))
                .andExpect(jsonPath("$.data.milestones").isArray())
                .andExpect(jsonPath("$.data.milestones[0].status").value("PLACED"));
    }

    @Test
    public void testCreateOrder_InvalidPayload() throws Exception {
        OrderRequest request = new OrderRequest(null, UUID.randomUUID());

        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("error"))
                .andExpect(jsonPath("$.message").value("Shipping address ID is required"));
    }

    @Test
    public void testTrackOrder_NotFound() throws Exception {
        mockMvc.perform(get("/api/v1/orders/" + UUID.randomUUID() + "/track")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value("error"))
                .andExpect(jsonPath("$.message").value("Order not found"));
    }
}
