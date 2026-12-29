package com.orderflow.inventory;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
@EnableScheduling
@EnableCaching
public class MessagingConfig {

    public static final String STOCK_RESERVED = "stock-reserved";
    public static final String STOCK_REJECTED = "stock-rejected";

    @Bean
    NewTopic stockReservedTopic() {
        return TopicBuilder.name(STOCK_RESERVED).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic stockRejectedTopic() {
        return TopicBuilder.name(STOCK_REJECTED).partitions(3).replicas(1).build();
    }

    // Retry a failing message 3 times, then move it to a dead-letter topic
    // so one bad message can't block all the others.
    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> kafka) {
        return new DefaultErrorHandler(new DeadLetterPublishingRecoverer(kafka), new FixedBackOff(1000, 3));
    }
}
