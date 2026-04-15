package com.postwork.velvetvinewebhook.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.postwork.velvetvinewebhook.exception.DownstreamServiceException;
import com.postwork.velvetvinewebhook.model.internal.DeliveryEvent;
import com.postwork.velvetvinewebhook.model.internal.LoyaltyRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Service
@RequiredArgsConstructor
@Slf4j
public class LoyaltyService {

    @Value("${downstream.loyalty.url}")
    private String loyaltyApiUrl;

    @Value("${downstream.loyalty.timeout-ms}")
    private int timeoutMs;

    private final ObjectMapper objectMapper;

    private static final int DELIVERY_POINTS = 50;

    /**
     * Awards loyalty points for a confirmed delivery.
     * Retries up to 3 times with exponential backoff on failure.
     *
     * @param event the processed delivery event
     */
    @Retryable(
            retryFor = {DownstreamServiceException.class, IOException.class},
            maxAttemptsExpression = "${retry.max-attempts}",
            backoff = @Backoff(
                    delayExpression = "${retry.initial-interval-ms}",
                    multiplierExpression = "${retry.multiplier}",
                    maxDelayExpression = "${retry.max-interval-ms}"
            )
    )
    public void awardLoyaltyPoints(DeliveryEvent event) {
        log.info("Awarding {} loyalty points to customer '{}'",
                DELIVERY_POINTS, event.getCustomerId());

        LoyaltyRequest request = LoyaltyRequest.builder()
                .customerId(event.getCustomerId())
                .trackingNumber(event.getTrackingNumber())
                .orderId(event.getOrderId())
                .eventType("DELIVERY_CONFIRMED")
                .pointsToAward(DELIVERY_POINTS)
                .deliveryTimestamp(event.getDeliveryTimestamp())
                .source("velvet-vine-webhook-middleware")
                .build();

        try {
            String requestBody = objectMapper.writeValueAsString(request);
            log.debug("Loyalty API request: {}", requestBody);

            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofMillis(timeoutMs))
                    .build();

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(loyaltyApiUrl))
                    .timeout(Duration.ofMillis(timeoutMs))
                    .header("Content-Type", "application/json")
                    .header("X-Source", "velvet-vine-webhook")
                    .header("X-Customer-Id", event.getCustomerId())
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            HttpResponse<String> response = client.send(
                    httpRequest, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                log.info("✓ Loyalty points awarded successfully. Response: {}",
                        response.body());
            } else {
                log.error("Loyalty API returned error status: {} — Body: {}",
                        response.statusCode(), response.body());
                throw new DownstreamServiceException(
                        "LoyaltyAPI",
                        "Non-2xx response: " + response.statusCode()
                );
            }

        } catch (DownstreamServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to call Loyalty API", e);
            throw new DownstreamServiceException("LoyaltyAPI",
                    "Request failed: " + e.getMessage(), e);
        }
    }

    /**
     * Recovery method called after all retry attempts are exhausted.
     * Logs the failure for manual reconciliation.
     */
    @Recover
    public void recoverLoyaltyPoints(DownstreamServiceException ex, DeliveryEvent event) {
        log.error("""
                        ╔══════════════════════════════════════════════════════════
                        ║ LOYALTY SERVICE EXHAUSTED ALL RETRIES
                        ║ Customer:  {}
                        ║ Tracking:  {}
                        ║ Order:     {}
                        ║ Error:     {}
                        ║ Action:    Manual reconciliation required
                        ╚══════════════════════════════════════════════════════════
                        """,
                event.getCustomerId(),
                event.getTrackingNumber(),
                event.getOrderId(),
                ex.getMessage()
        );
        // In production: publish to dead-letter queue, send alert, write to DB
    }

    @Recover
    public void recoverLoyaltyPoints(IOException ex, DeliveryEvent event) {
        log.error("Loyalty service I/O failure after retries for customer '{}': {}",
                event.getCustomerId(), ex.getMessage());
    }
}