package com.orderflow.payment;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class PaymentServiceTests {

    @Autowired PaymentService payments;
    @Autowired JdbcTemplate jdbc;

    @Test
    void chargesOnlyOnceWhenTheSameEventArrivesTwice() {
        Events.StockReserved event = new Events.StockReserved(UUID.randomUUID(), new BigDecimal("1000.00"));

        payments.process(event);
        payments.process(event);

        assertThat(events("payment-completed", event.orderId())).isEqualTo(1);
        assertThat(events("payment-failed", event.orderId())).isZero();
    }

    @Test
    void declinesOrdersOverTheLimit() {
        Events.StockReserved event = new Events.StockReserved(UUID.randomUUID(), new BigDecimal("1000.01"));

        payments.process(event);

        assertThat(events("payment-failed", event.orderId())).isEqualTo(1);
        assertThat(events("payment-completed", event.orderId())).isZero();
    }

    private int events(String topic, UUID orderId) {
        return jdbc.queryForObject("SELECT count(*) FROM outbox WHERE topic = ? AND message_key = ?",
                Integer.class, topic, orderId.toString());
    }
}
