package com.orderflow.order;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class OrderTests {

    @Test
    void ignoresLateEventsOnceConfirmed() {
        Order order = new Order("demo@example.com");
        assertThat(order.confirm()).isTrue();

        assertThat(order.markStockReserved()).isFalse();
        assertThat(order.cancel("too late")).isFalse();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(order.getFailureReason()).isNull();
    }

    @Test
    void keepsTheReasonWhenCancelled() {
        Order order = new Order("demo@example.com");
        assertThat(order.cancel("Not enough stock")).isTrue();

        assertThat(order.confirm()).isFalse();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(order.getFailureReason()).isEqualTo("Not enough stock");
    }
}
