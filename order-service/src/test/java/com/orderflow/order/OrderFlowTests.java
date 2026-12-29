package com.orderflow.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class OrderFlowTests {

    @Autowired OrderService orderService;
    @Autowired KafkaTemplate<String, String> kafka;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean ProductCatalog catalog;

    @BeforeEach
    void setUpCatalog() {
        when(catalog.findById(1L)).thenReturn(Optional.of(
                new ProductCatalog.Product(1L, "Mechanical Keyboard", new BigDecimal("89.99"))));
    }

    @Test
    void publishesTheOrderAndConfirmsItAfterPayment() {
        OrderResponse order = placeOrder();
        assertThat(order.status()).isEqualTo(OrderStatus.PENDING);
        assertThat(order.totalAmount()).isEqualByComparingTo("179.98");

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
                assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM outbox WHERE message_key = ? AND published_at IS NOT NULL",
                        Integer.class, order.id().toString())).isEqualTo(1));

        send("stock-reserved", order.id(), "{\"orderId\":\"%s\",\"totalAmount\":179.98}");
        awaitStatus(order.id(), OrderStatus.STOCK_RESERVED);

        send("payment-completed", order.id(), "{\"orderId\":\"%s\"}");
        awaitStatus(order.id(), OrderStatus.CONFIRMED);
    }

    @Test
    void cancelsTheOrderWhenPaymentFails() {
        OrderResponse order = placeOrder();

        send("payment-failed", order.id(), "{\"orderId\":\"%s\",\"reason\":\"Payment declined\"}");

        awaitStatus(order.id(), OrderStatus.CANCELLED);
        assertThat(orderService.get(order.id()).failureReason()).isEqualTo("Payment declined");
    }

    private OrderResponse placeOrder() {
        return orderService.create(new CreateOrderRequest("demo@example.com",
                List.of(new CreateOrderRequest.Item(1L, 2))));
    }

    private void send(String topic, UUID orderId, String json) {
        kafka.send(topic, orderId.toString(), json.formatted(orderId));
    }

    private void awaitStatus(UUID orderId, OrderStatus status) {
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
                assertThat(orderService.get(orderId).status()).isEqualTo(status));
    }
}
