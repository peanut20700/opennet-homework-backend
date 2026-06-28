package com.example.demo.mq;

import com.example.demo.model.mq.PointsEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.apache.rocketmq.common.message.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
public class PointsEventProducer {

    private static final Logger log = LoggerFactory.getLogger(PointsEventProducer.class);

    @Autowired
    private DefaultMQProducer producer;

    @Value("${app.mq.topic}")
    private String topic;

    @Value("${app.mq.max-retries}")
    private int maxRetries;

    @Value("${app.mq.retry-interval-ms}")
    private long retryIntervalMs;

    @Autowired
    private ObjectMapper objectMapper;

    public void sendEvent(PointsEvent event) {
        String json;
        try {
            json = objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException ex) {
            log.error("Failed to serialize points event", ex);
            return;
        }

        int retryLimit = Math.max(1, maxRetries);
        for (int attempt = 1; attempt <= retryLimit; attempt++) {
            try {
                Message message = new Message(topic, json.getBytes(StandardCharsets.UTF_8));
                message.setKeys(event.getEventId());
                producer.send(message);
                return;
            } catch (Exception ex) {
                log.warn("Failed to send points event, attempt {}/{}", attempt, retryLimit, ex);
                sleepBeforeRetry(attempt, retryLimit);
            }
        }
        log.error("Failed to send points event after {} attempts: {}", retryLimit, json);
    }

    private void sleepBeforeRetry(int attempt, int maxRetries) {
        if (attempt >= maxRetries) {
            return;
        }
        try {
            Thread.sleep(retryIntervalMs);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
