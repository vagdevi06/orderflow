package com.orderflow.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        String customerEmail,
        OrderStatus status,
        BigDecimal totalAmount,
        String failureReason,
        Instant createdAt,
        Instant updatedAt,
        List<Item> items) {

    public record Item(Long productId, String productName, BigDecimal unitPrice, int quantity) {
    }

    static OrderResponse from(Order order) {
        List<Item> items = order.getItems().stream()
                .map(i -> new Item(i.getProductId(), i.getProductName(), i.getUnitPrice(), i.getQuantity()))
                .toList();
        return new OrderResponse(order.getId(), order.getCustomerEmail(), order.getStatus(),
                order.getTotalAmount(), order.getFailureReason(), order.getCreatedAt(),
                order.getUpdatedAt(), items);
    }
}
