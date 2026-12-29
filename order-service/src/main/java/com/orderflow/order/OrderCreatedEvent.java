package com.orderflow.order;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record OrderCreatedEvent(UUID orderId, BigDecimal totalAmount, List<Item> items) {

    public record Item(Long productId, int quantity) {
    }

    static OrderCreatedEvent from(Order order) {
        return new OrderCreatedEvent(order.getId(), order.getTotalAmount(),
                order.getItems().stream()
                        .map(i -> new Item(i.getProductId(), i.getQuantity()))
                        .toList());
    }
}
