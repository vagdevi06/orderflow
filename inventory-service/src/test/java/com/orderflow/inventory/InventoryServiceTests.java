package com.orderflow.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class InventoryServiceTests {

    private static final long KEYBOARD = 1;
    private static final long HEADPHONES = 6;

    @Autowired InventoryService inventory;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void resetStock() {
        jdbc.update("DELETE FROM reservations");
        jdbc.update("UPDATE products SET available = 50 WHERE id = ?", KEYBOARD);
        jdbc.update("UPDATE products SET available = 2 WHERE id = ?", HEADPHONES);
    }

    @Test
    void neverOversellsWhenManyOrdersArriveAtOnce() throws Exception {
        int customers = 20;
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> results = new ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(customers)) {
            for (int i = 0; i < customers; i++) {
                results.add(pool.submit(() -> {
                    start.await();
                    inventory.reserve(order(UUID.randomUUID(), item(HEADPHONES, 1)));
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> result : results) {
                result.get();
            }
        }

        assertThat(reservations("RESERVED")).isEqualTo(2);
        assertThat(reservations("REJECTED")).isEqualTo(18);
        assertThat(available(HEADPHONES)).isZero();
    }

    @Test
    void reservesOnlyOnceWhenTheSameEventArrivesTwice() {
        Events.OrderCreated event = order(UUID.randomUUID(), item(KEYBOARD, 3));

        inventory.reserve(event);
        inventory.reserve(event);

        assertThat(available(KEYBOARD)).isEqualTo(47);
    }

    @Test
    void takesNothingWhenOneItemIsOutOfStock() {
        inventory.reserve(order(UUID.randomUUID(), item(KEYBOARD, 1), item(HEADPHONES, 5)));

        assertThat(available(KEYBOARD)).isEqualTo(50);
        assertThat(available(HEADPHONES)).isEqualTo(2);
        assertThat(reservations("REJECTED")).isEqualTo(1);
    }

    @Test
    void putsStockBackOnlyOnce() {
        UUID orderId = UUID.randomUUID();
        inventory.reserve(order(orderId, item(KEYBOARD, 5)));
        assertThat(available(KEYBOARD)).isEqualTo(45);

        inventory.release(orderId);
        inventory.release(orderId);

        assertThat(available(KEYBOARD)).isEqualTo(50);
    }

    private static Events.OrderCreated order(UUID id, Events.OrderCreated.Item... items) {
        return new Events.OrderCreated(id, new BigDecimal("100.00"), List.of(items));
    }

    private static Events.OrderCreated.Item item(long productId, int quantity) {
        return new Events.OrderCreated.Item(productId, quantity);
    }

    private int available(long productId) {
        return jdbc.queryForObject("SELECT available FROM products WHERE id = ?", Integer.class, productId);
    }

    private int reservations(String status) {
        return jdbc.queryForObject("SELECT count(*) FROM reservations WHERE status = ?", Integer.class, status);
    }
}
