package com.postwork.velvetvinewebhook.service;

import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Slf4j
@ConfigurationProperties(prefix = "webhook.events")
@Setter
public class EventFilterService {

    @Getter
    private List<String> accepted;

    private List<String> ignored;

    /**
     * Determines if an event type should be processed downstream.
     *
     * @param eventType the event type from the webhook payload
     * @return true if the event should be processed
     */
    public boolean shouldProcess(String eventType) {
        if (eventType == null || eventType.isBlank()) {
            log.warn("Received webhook with null/empty event type — skipping");
            return false;
        }

        String normalized = eventType.toLowerCase().trim();

        if (accepted != null && accepted.contains(normalized)) {
            log.info("Event type '{}' is ACCEPTED for processing", eventType);
            return true;
        }

        if (ignored != null && ignored.contains(normalized)) {
            log.info("Event type '{}' is IGNORED (not a delivery event)", eventType);
            return false;
        }

        // Unknown events are logged and ignored by default (safe default)
        log.warn("Unknown event type '{}' — ignoring by default", eventType);
        return false;
    }

}