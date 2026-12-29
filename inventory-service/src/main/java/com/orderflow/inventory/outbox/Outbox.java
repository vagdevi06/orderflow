package com.orderflow.inventory.outbox;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Component
public class Outbox {

    private final OutboxRepository repository;
    private final JsonMapper jsonMapper;

    public Outbox(OutboxRepository repository, JsonMapper jsonMapper) {
        this.repository = repository;
        this.jsonMapper = jsonMapper;
    }

    // MANDATORY: fails unless the caller already has a transaction open,
    // so an event can never be saved separately from the change it describes.
    @Transactional(propagation = Propagation.MANDATORY)
    public void add(String topic, String key, Object event) {
        repository.save(new OutboxMessage(topic, key, jsonMapper.writeValueAsString(event)));
    }
}
