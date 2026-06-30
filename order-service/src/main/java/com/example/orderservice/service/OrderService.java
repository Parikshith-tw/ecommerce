package com.example.orderservice.service;

import com.example.orderservice.dto.*;
import com.example.orderservice.event.*;
import com.example.orderservice.model.Order;
import com.example.orderservice.model.OrderItem;
import com.example.orderservice.model.OrderStatusHistory;
import com.example.orderservice.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final OutboxService outboxService;

    public OrderService(OrderRepository orderRepository, OutboxService outboxService) {
        this.orderRepository = orderRepository;
        this.outboxService = outboxService;
    }

    @Transactional
    public OrderResponse createOrder(OrderRequest request) {
        if (request.shippingAddressId() == null) {
            throw new IllegalArgumentException("Shipping address ID is required");
        }
        if (request.paymentMethodId() == null) {
            throw new IllegalArgumentException("Payment method ID is required");
        }

        Order order = new Order();
        order.setId(UUID.randomUUID());
        order.setShippingAddressId(request.shippingAddressId());
        order.setPaymentMethodId(request.paymentMethodId());
        order.setStatus("PLACED");
        order.setCreatedAt(LocalDateTime.now());

        // Create items from request if present, otherwise fall back to mock items
        List<OrderItem> items = new ArrayList<>();
        if (request.items() != null && !request.items().isEmpty()) {
            for (OrderItemRequest itemReq : request.items()) {
                OrderItem item = new OrderItem();
                item.setOrder(order);
                item.setProductId(itemReq.productId());
                item.setQuantity(itemReq.quantity());
                item.setPrice(itemReq.price());
                items.add(item);
            }
        } else {
            OrderItem item1 = new OrderItem();
            item1.setOrder(order);
            item1.setProductId(1L); // iPhone 15
            item1.setQuantity(2);
            item1.setPrice(new BigDecimal("799.99"));
            items.add(item1);

            OrderItem item2 = new OrderItem();
            item2.setOrder(order);
            item2.setProductId(3L); // Mechanical Keyboard
            item2.setQuantity(1);
            item2.setPrice(new BigDecimal("120.00"));
            items.add(item2);
        }

        order.setItems(items);

        // Calculate total price
        BigDecimal total = items.stream()
                .map(item -> item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        order.setTotalPrice(total);

        // Create status history
        OrderStatusHistory history = new OrderStatusHistory();
        history.setOrder(order);
        history.setStatus("PLACED");
        history.setChangedAt(order.getCreatedAt());
        history.setComment("Order created and placed successfully.");
        order.setStatusHistory(List.of(history));

        Order saved = orderRepository.save(order);

        // Save OrderPlacedEvent to outbox inside the same transaction
        List<OrderItemEvent> eventItems = saved.getItems().stream()
                .map(item -> new OrderItemEvent(item.getProductId(), item.getQuantity(), item.getPrice()))
                .collect(Collectors.toList());

        outboxService.saveEvent(
                UUID.randomUUID(),
                "Order",
                saved.getId().toString(),
                "OrderPlaced",
                new OrderPlacedEvent(UUID.randomUUID(), saved.getId(), eventItems)
        );

        return mapToOrderResponse(saved);
    }

    @Transactional(readOnly = true)
    public OrderTrackingResponse getOrderTracking(UUID orderId) {
        Order order = orderRepository.findById(orderId).orElse(null);
        if (order == null) {
            return null;
        }

        List<StatusMilestone> milestones = order.getStatusHistory().stream()
                .map(h -> new StatusMilestone(h.getStatus(), h.getChangedAt(), h.getComment()))
                .sorted((m1, m2) -> m1.changedAt().compareTo(m2.changedAt()))
                .collect(Collectors.toList());

        LocalDateTime lastUpdated = milestones.isEmpty() 
                ? order.getCreatedAt() 
                : milestones.get(milestones.size() - 1).changedAt();

        return new OrderTrackingResponse(
                order.getId(),
                order.getStatus(),
                lastUpdated,
                milestones
        );
    }

    private OrderResponse mapToOrderResponse(Order order) {
        List<OrderItemResponse> itemResponses = order.getItems().stream()
                .map(item -> new OrderItemResponse(
                        item.getId(),
                        item.getProductId(),
                        item.getQuantity(),
                        item.getPrice()
                ))
                .collect(Collectors.toList());

        return new OrderResponse(
                order.getId(),
                order.getShippingAddressId(),
                order.getPaymentMethodId(),
                order.getTotalPrice(),
                order.getStatus(),
                order.getCreatedAt(),
                itemResponses
        );
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(UUID orderId) {
        Order order = orderRepository.findById(orderId).orElse(null);
        return order != null ? mapToOrderResponse(order) : null;
    }
}
