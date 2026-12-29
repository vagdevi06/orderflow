package com.orderflow.payment;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class PaymentListener {

    private final PaymentService payments;
    private final JsonMapper jsonMapper;

    public PaymentListener(PaymentService payments, JsonMapper jsonMapper) {
        this.payments = payments;
        this.jsonMapper = jsonMapper;
    }

    @KafkaListener(topics = "stock-reserved")
    public void onStockReserved(String json) {
        payments.process(jsonMapper.readValue(json, Events.StockReserved.class));
    }
}
