package com.postwork.velvetvinewebhook.service;


import com.postwork.velvetvinewebhook.model.internal.DeliveryEvent;
import com.postwork.velvetvinewebhook.model.payload.Address;
import com.postwork.velvetvinewebhook.model.payload.ShippingWebhookPayload;
import com.postwork.velvetvinewebhook.model.payload.TrackingEvent;
import com.postwork.velvetvinewebhook.util.TimestampUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class WebhookTransformationService {

    private final CustomerMappingService customerMappingService;
    private final TimestampUtil timestampUtil;

    /**
     * Transforms a raw shipping webhook payload into our internal DeliveryEvent model.
     * Extracts: tracking number, delivery timestamp, customer ID mapping.
     *
     * @param payload the validated, parsed shipping webhook
     * @return transformed DeliveryEvent ready for downstream consumption
     */
    public DeliveryEvent transform(ShippingWebhookPayload payload) {
        log.info("Transforming payload for tracking number: {}", payload.getTrackingNumber());

        // Set MDC context for structured logging
        MDC.put("trackingNumber", payload.getTrackingNumber());

        try {
            // Extract delivery timestamp
            String rawTimestamp = Optional.ofNullable(payload.getEvent())
                    .map(TrackingEvent::getTimestamp)
                    .orElse(null);
            Instant deliveryTimestamp = timestampUtil.parseTimestamp(rawTimestamp);

            // Resolve customer ID
            String customerId = customerMappingService.resolveCustomerId(
                    payload.getOrderId(),
                    payload.getRecipientEmail(),
                    payload.getTrackingNumber()
            );

            // Extract delivery location
            String deliveryCity = Optional.ofNullable(payload.getEvent())
                    .map(TrackingEvent::getLocation)
                    .map(Address::getCity)
                    .orElse("Unknown");

            String deliveryState = Optional.ofNullable(payload.getEvent())
                    .map(TrackingEvent::getLocation)
                    .map(Address::getState)
                    .orElse("Unknown");

            DeliveryEvent event = DeliveryEvent.builder()
                    .trackingNumber(payload.getTrackingNumber())
                    .customerId(customerId)
                    .orderId(payload.getOrderId())
                    .deliveryTimestamp(deliveryTimestamp)
                    .carrier(payload.getCarrier())
                    .recipientEmail(payload.getRecipientEmail())
                    .deliveryCity(deliveryCity)
                    .deliveryState(deliveryState)
                    .webhookId(payload.getWebhookId())
                    .processedAt(Instant.now())
                    .build();

            log.info("Transformation complete — Customer: {}, Delivered at: {}",
                    customerId, deliveryTimestamp);
            log.debug("Transformed event: {}", event);

            return event;

        } finally {
            MDC.remove("trackingNumber");
        }
    }
}