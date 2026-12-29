package com.orderflow.inventory;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class Events {

    private Events() {
    }

    public record OrderCreated(UUID orderId, BigDecimal totalAmount, List<Item> items) {
        public record Item(Long productId, int quantity) {
        }
    }

    public record StockReserved(UUID orderId, BigDecimal totalAmount) {
    }

    public record StockRejected(UUID orderId, String reason) {
    }

    public record PaymentFailed(UUID orderId, String reason) {
    }
}
