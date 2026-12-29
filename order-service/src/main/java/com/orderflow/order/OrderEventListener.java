package com.orderflow.order;

import java.util.UUID;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class OrderEventListener {

    record OrderEvent(UUID orderId, String reason) {
    }

    private final OrderStatusUpdater updater;
    private final JsonMapper jsonMapper;

    public OrderEventListener(OrderStatusUpdater updater, JsonMapper jsonMapper) {
        this.updater = updater;
        this.jsonMapper = jsonMapper;
    }

    @KafkaListener(topics = "stock-reserved")
    public void onStockReserved(String json) {
        updater.update(parse(json).orderId(), Order::markStockReserved);
    }

    @KafkaListener(topics = "payment-completed")
    public void onPaymentCompleted(String json) {
        updater.update(parse(json).orderId(), Order::confirm);
    }

    @KafkaListener(topics = {"stock-rejected", "payment-failed"})
    public void onFailure(String json) {
        OrderEvent event = parse(json);
        updater.update(event.orderId(), order -> order.cancel(event.reason()));
    }

    private OrderEvent parse(String json) {
        return jsonMapper.readValue(json, OrderEvent.class);
    }
}
