package com.example.orderservice.consumer;

import com.example.orderservice.event.InventoryReservationFailedEvent;
import com.example.orderservice.event.OrderCancelledEvent;
import com.example.orderservice.event.OrderItemEvent;
import com.example.orderservice.model.Order;
import com.example.orderservice.model.OrderStatusHistory;
import com.example.orderservice.model.ProcessedEvent;
import com.example.orderservice.repository.OrderRepository;
import com.example.orderservice.repository.ProcessedEventRepository;
import com.example.orderservice.service.OutboxService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class ProductEventsConsumer {

    private final ObjectMapper objectMapper;
    private final ProcessedEventRepository processedEventRepository;
    private final OrderRepository orderRepository;
    private final OutboxService outboxService;

    public ProductEventsConsumer(
            ObjectMapper objectMapper,
            ProcessedEventRepository processedEventRepository,
            OrderRepository orderRepository,
            OutboxService outboxService
    ) {
        this.objectMapper = objectMapper;
        this.processedEventRepository = processedEventRepository;
        this.orderRepository = orderRepository;
        this.outboxService = outboxService;
    }

    @KafkaListener(topics = "product-events", groupId = "order-service-group")
    @Transactional
    public void consume(String message) {
        try {
            JsonNode rootNode = objectMapper.readTree(message);
            UUID eventId = UUID.fromString(rootNode.path("eventId").asText());
            String orderIdStr = rootNode.path("orderId").asText();
            UUID orderId = UUID.fromString(orderIdStr);

            // 1. Idempotency Check
            if (processedEventRepository.existsById(eventId)) {
                System.out.println("Duplicate event detected, skipping: " + eventId);
                return;
            }

            Order order = orderRepository.findById(orderId).orElse(null);
            if (order == null) {
                System.err.println("Order not found for ID: " + orderId);
                return;
            }

            // Determine if Reserved or ReservationFailed
            if (rootNode.has("reason")) {
                handleReservationFailed(order, rootNode);
            } else {
                handleReservationSuccess(order);
            }

            // Record event as processed
            processedEventRepository.save(new ProcessedEvent(eventId, LocalDateTime.now()));

        } catch (Exception e) {
            System.err.println("Error processing product event: " + e.getMessage());
            throw new RuntimeException("Re-throwing exception to trigger Kafka consumer retry: " + e.getMessage(), e);
        }
    }

    private void handleReservationSuccess(Order order) {
        System.out.println("Inventory reserved successfully for order: " + order.getId() + ". Starting payment simulation...");
        
        // Simulating Payment
        boolean paymentSuccess = true; 
        
        if (paymentSuccess) {
            order.setStatus("COMPLETED");
            OrderStatusHistory history = new OrderStatusHistory();
            history.setOrder(order);
            history.setStatus("COMPLETED");
            history.setChangedAt(LocalDateTime.now());
            history.setComment("Payment processed successfully. Order is complete.");
            order.getStatusHistory().add(history);
            orderRepository.save(order);
            System.out.println("Payment processed successfully. Order completed: " + order.getId());
        } else {
            // Revert status to CANCELLED and trigger Compensating Rollback in Inventory
            order.setStatus("CANCELLED");
            OrderStatusHistory history = new OrderStatusHistory();
            history.setOrder(order);
            history.setStatus("CANCELLED");
            history.setChangedAt(LocalDateTime.now());
            history.setComment("Payment failed. Order cancelled.");
            order.getStatusHistory().add(history);
            orderRepository.save(order);

            // Write OrderCancelledEvent to outbox
            List<OrderItemEvent> eventItems = order.getItems().stream()
                    .map(item -> new OrderItemEvent(item.getProductId(), item.getQuantity(), item.getPrice()))
                    .collect(Collectors.toList());

            outboxService.saveEvent(
                    UUID.randomUUID(),
                    "Order",
                    order.getId().toString(),
                    "OrderCancelled",
                    new OrderCancelledEvent(UUID.randomUUID(), order.getId(), eventItems)
            );
            System.err.println("Payment failed. Order cancelled & rollback triggered: " + order.getId());
        }
    }

    private void handleReservationFailed(Order order, JsonNode rootNode) throws Exception {
        InventoryReservationFailedEvent event = objectMapper.treeToValue(rootNode, InventoryReservationFailedEvent.class);
        System.err.println("Inventory reservation failed for order: " + order.getId() + ". Reason: " + event.reason());

        order.setStatus("CANCELLED");
        OrderStatusHistory history = new OrderStatusHistory();
        history.setOrder(order);
        history.setStatus("CANCELLED");
        history.setChangedAt(LocalDateTime.now());
        history.setComment("Cancelled: " + event.reason());
        order.getStatusHistory().add(history);
        orderRepository.save(order);
    }
}
