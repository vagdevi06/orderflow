package com.orderflow.payment;

import java.math.BigDecimal;
import java.util.UUID;

public final class Events {

    private Events() {
    }

    public record StockReserved(UUID orderId, BigDecimal totalAmount) {
    }

    public record PaymentCompleted(UUID orderId) {
    }

    public record PaymentFailed(UUID orderId, String reason) {
    }
}
