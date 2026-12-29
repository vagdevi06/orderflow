package com.orderflow.inventory;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class InventoryListener {

    private final InventoryService inventory;
    private final JsonMapper jsonMapper;

    public InventoryListener(InventoryService inventory, JsonMapper jsonMapper) {
        this.inventory = inventory;
        this.jsonMapper = jsonMapper;
    }

    @KafkaListener(topics = "order-created")
    public void onOrderCreated(String json) {
        inventory.reserve(jsonMapper.readValue(json, Events.OrderCreated.class));
    }

    @KafkaListener(topics = "payment-failed")
    public void onPaymentFailed(String json) {
        inventory.release(jsonMapper.readValue(json, Events.PaymentFailed.class).orderId());
    }
}
