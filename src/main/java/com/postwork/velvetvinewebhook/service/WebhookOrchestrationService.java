package com.postwork.velvetvinewebhook.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.postwork.velvetvinewebhook.carrier.CarrierAdapterFactory;
import com.postwork.velvetvinewebhook.exception.PayloadParsingException;
import com.postwork.velvetvinewebhook.model.internal.DeliveryEvent;
import com.postwork.velvetvinewebhook.model.payload.ShippingWebhookPayload;
import com.postwork.velvetvinewebhook.model.response.WebhookResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class WebhookOrchestrationService {

    private final WebhookValidationService validationService;
    private final EventFilterService eventFilterService;
    private final WebhookTransformationService transformationService;
    private final LoyaltyService loyaltyService;
    private final NotificationService notificationService;
    private final CarrierAdapterFactory carrierAdapterFactory;
    private final ObjectMapper objectMapper;

    /**
     * Main orchestration pipeline:
     * 1. Validate signature and timestamp
     * 2. Parse and normalize payload
     * 3. Filter by event type
     * 4. Transform to internal model
     * 5. Dispatch to downstream services
     *
     * @param rawBody          raw bytes of the HTTP request body
     * @param signature        HMAC signature from header
     * @param rawPayloadString raw JSON string for parsing
     * @return WebhookResponse indicating processing result
     */
    public WebhookResponse process(byte[] rawBody,
                                   String signature,
                                   String rawPayloadString) {
        log.info("═══════ Webhook Processing Pipeline Started ═══════");

        // STEP 1: Validate signature & timestamp
        ShippingWebhookPayload payload = quickParseForTimestamp(rawPayloadString);
        String issuedAt = payload != null ? payload.getIssuedAt() : null;

        validationService.validate(rawBody, signature, issuedAt);

        // STEP 2: Full parse with carrier normalization
        ShippingWebhookPayload normalizedPayload = parseAndNormalize(rawPayloadString);

        log.info("Processing webhook — Carrier: {}, Tracking: {}, Event: {}",
                normalizedPayload.getCarrier(),
                normalizedPayload.getTrackingNumber(),
                normalizedPayload.getEvent() != null
                        ? normalizedPayload.getEvent().getEventType() : "UNKNOWN"
        );

        // STEP 3: Event filter
        String eventType = normalizedPayload.getEvent() != null
                ? normalizedPayload.getEvent().getEventType()
                : "";

        if (!eventFilterService.shouldProcess(eventType)) {
            log.info("Event '{}' filtered out — no downstream processing required", eventType);
            return WebhookResponse.ignored(
                    normalizedPayload.getTrackingNumber(),
                    eventType,
                    normalizedPayload.getWebhookId()
            );
        }

        // STEP 4: Transform payload
        DeliveryEvent deliveryEvent = transformationService.transform(normalizedPayload);
        logDeliveryEvent(deliveryEvent);

        // STEP 5: Dispatch to downstream services (independent of each other)
        dispatchToDownstream(deliveryEvent);

        log.info("═══════ Webhook Processing Pipeline Complete ═══════");

        return WebhookResponse.acknowledged(
                deliveryEvent.getTrackingNumber(),
                deliveryEvent.getCustomerId(),
                deliveryEvent.getWebhookId(),
                eventType
        );
    }

    private void dispatchToDownstream(DeliveryEvent event) {
        // Loyalty service dispatch
        try {
            loyaltyService.awardLoyaltyPoints(event);
        } catch (Exception e) {
            log.error("Loyalty service dispatch failed (non-blocking): {}", e.getMessage());
            // Non-blocking: notification still proceeds
        }

        // Notification service dispatch
        try {
            notificationService.sendDeliveryNotification(event);
        } catch (Exception e) {
            log.error("Notification service dispatch failed (non-blocking): {}", e.getMessage());
        }
    }

    private ShippingWebhookPayload quickParseForTimestamp(String rawJson) {
        try {
            return objectMapper.readValue(rawJson, ShippingWebhookPayload.class);
        } catch (Exception e) {
            log.debug("Quick parse failed (non-critical): {}", e.getMessage());
            return null;
        }
    }

    private ShippingWebhookPayload parseAndNormalize(String rawJson) {
        try {
            Map<String, Object> rawMap = objectMapper.readValue(
                    rawJson, new TypeReference<>() {
                    });

            // Detect carrier from raw map
            String carrier = rawMap.containsKey("carrier")
                    ? rawMap.get("carrier").toString()
                    : "generic";

            return carrierAdapterFactory
                    .getAdapter(carrier)
                    .normalize(rawMap);

        } catch (Exception e) {
            throw new PayloadParsingException(
                    "Failed to parse webhook payload: " + e.getMessage(), e);
        }
    }

    private void logDeliveryEvent(DeliveryEvent event) {
        log.info("""
                        
                        ┌──────────────────────────────────────────────────┐
                        │           DELIVERY EVENT PROCESSED               │
                        ├──────────────────────────────────────────────────┤
                        │  Customer ID:    {}
                        │  Tracking #:     {}
                        │  Order ID:       {}
                        │  Carrier:        {}
                        │  Delivered At:   {}
                        │  Location:       {}, {}
                        │  Recipient:      {}
                        │  Processed At:   {}
                        └──────────────────────────────────────────────────┘
                        """,
                event.getCustomerId(),
                event.getTrackingNumber(),
                event.getOrderId(),
                event.getCarrier(),
                event.getDeliveryTimestamp(),
                event.getDeliveryCity(),
                event.getDeliveryState(),
                event.getRecipientEmail(),
                event.getProcessedAt()
        );
    }
}