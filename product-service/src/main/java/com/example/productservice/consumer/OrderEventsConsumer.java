package com.example.productservice.consumer;

import com.example.productservice.event.*;
import com.example.productservice.model.ProcessedEvent;
import com.example.productservice.model.Product;
import com.example.productservice.repository.ProcessedEventRepository;
import com.example.productservice.repository.ProductRepository;
import com.example.productservice.service.OutboxService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
public class OrderEventsConsumer {

    private final ObjectMapper objectMapper;
    private final ProcessedEventRepository processedEventRepository;
    private final ProductRepository productRepository;
    private final OutboxService outboxService;

    public OrderEventsConsumer(
            ObjectMapper objectMapper,
            ProcessedEventRepository processedEventRepository,
            ProductRepository productRepository,
            OutboxService outboxService
    ) {
        this.objectMapper = objectMapper;
        this.processedEventRepository = processedEventRepository;
        this.productRepository = productRepository;
        this.outboxService = outboxService;
    }

    @KafkaListener(topics = "order-events", groupId = "product-service-group")
    @Transactional
    public void consume(String message) {
        try {
            JsonNode rootNode = objectMapper.readTree(message);
            UUID eventId = UUID.fromString(rootNode.path("eventId").asText());
            String orderIdStr = rootNode.path("orderId").asText();
            UUID orderId = UUID.fromString(orderIdStr);

            // 1. Idempotency / Deduplication Check
            if (processedEventRepository.existsById(eventId)) {
                System.out.println("Duplicate event detected, skipping: " + eventId);
                return;
            }

            // Determine Event Type
            if (rootNode.has("items")) {
                handleOrderPlaced(eventId, orderId, rootNode);
            } else {
                handleOrderCancelled(eventId, orderId, rootNode);
            }

            // Record event as processed in the same transaction
            processedEventRepository.save(new ProcessedEvent(eventId, java.time.LocalDateTime.now()));

        } catch (Exception e) {
            System.err.println("Error processing order event message: " + e.getMessage());
            throw new RuntimeException("Re-throwing exception to trigger Kafka consumer retry: " + e.getMessage(), e);
        }
    }

    private void handleOrderPlaced(UUID eventId, UUID orderId, JsonNode rootNode) throws Exception {
        OrderPlacedEvent event = objectMapper.treeToValue(rootNode, OrderPlacedEvent.class);
        System.out.println("Processing OrderPlacedEvent for order: " + orderId);

        boolean stockSufficient = true;
        String failReason = "";

        // Check stock for all items
        for (OrderItemEvent item : event.items()) {
            Product product = productRepository.findById(item.productId()).orElse(null);
            if (product == null) {
                stockSufficient = false;
                failReason = "Product with ID " + item.productId() + " not found";
                break;
            }
            if (product.getInventoryCount() < item.quantity()) {
                stockSufficient = false;
                failReason = "Insufficient stock for product: " + product.getName() + ". Available: " + product.getInventoryCount();
                break;
            }
        }

        if (stockSufficient) {
            // Deduct stock
            for (OrderItemEvent item : event.items()) {
                Product product = productRepository.findById(item.productId()).orElseThrow();
                product.setInventoryCount(product.getInventoryCount() - item.quantity());
                productRepository.save(product);
            }

            // Write InventoryReservedEvent to outbox
            outboxService.saveEvent(
                    UUID.randomUUID(),
                    "Order",
                    orderId.toString(),
                    "InventoryReserved",
                    new InventoryReservedEvent(UUID.randomUUID(), orderId)
            );
            System.out.println("Inventory reserved successfully for order: " + orderId);
        } else {
            // Write InventoryReservationFailedEvent to outbox
            outboxService.saveEvent(
                    UUID.randomUUID(),
                    "Order",
                    orderId.toString(),
                    "InventoryReservationFailed",
                    new InventoryReservationFailedEvent(UUID.randomUUID(), orderId, failReason)
            );
            System.err.println("Inventory reservation failed for order: " + orderId + ". Reason: " + failReason);
        }
    }

    private void handleOrderCancelled(UUID eventId, UUID orderId, JsonNode rootNode) throws Exception {
        OrderCancelledEvent event = objectMapper.treeToValue(rootNode, OrderCancelledEvent.class);
        System.out.println("Processing OrderCancelledEvent (compensating transaction) for order: " + orderId);

        if (event.items() != null) {
            for (OrderItemEvent item : event.items()) {
                Product product = productRepository.findById(item.productId()).orElse(null);
                if (product != null) {
                    product.setInventoryCount(product.getInventoryCount() + item.quantity());
                    productRepository.save(product);
                    System.out.println("Stock restocked for product " + item.productId() + " by quantity: " + item.quantity());
                }
            }
        }
    }
}
