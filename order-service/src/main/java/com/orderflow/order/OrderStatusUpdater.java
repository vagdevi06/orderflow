package com.orderflow.order;

import java.util.UUID;
import java.util.function.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderStatusUpdater {

    private static final Logger log = LoggerFactory.getLogger(OrderStatusUpdater.class);

    private final OrderRepository orders;

    public OrderStatusUpdater(OrderRepository orders) {
        this.orders = orders;
    }

    @Transactional
    public void update(UUID orderId, Predicate<Order> change) {
        orders.findById(orderId).ifPresentOrElse(order -> {
            if (change.test(order)) {
                log.info("Order {} is now {}", orderId, order.getStatus());
            } else {
                log.info("Ignored a late or duplicate event for order {}", orderId);
            }
        }, () -> log.warn("Received an event for unknown order {}", orderId));
    }
}
