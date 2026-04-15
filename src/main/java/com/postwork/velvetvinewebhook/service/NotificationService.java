package com.postwork.velvetvinewebhook.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.postwork.velvetvinewebhook.exception.DownstreamServiceException;
import com.postwork.velvetvinewebhook.model.internal.DeliveryEvent;
import com.postwork.velvetvinewebhook.model.internal.NotificationRequest;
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
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    @Value("${downstream.notification.url}")
    private String notificationApiUrl;

    @Value("${downstream.notification.timeout-ms}")
    private int timeoutMs;

    private final ObjectMapper objectMapper;

    /**
     * Sends a delivery notification to the customer.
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
    public void sendDeliveryNotification(DeliveryEvent event) {
        log.info("Sending delivery notification to '{}'", event.getRecipientEmail());

        NotificationRequest request = NotificationRequest.builder()
                .customerId(event.getCustomerId())
                .recipientEmail(event.getRecipientEmail())
                .notificationType("DELIVERY_CONFIRMED")
                .trackingNumber(event.getTrackingNumber())
                .orderId(event.getOrderId())
                .deliveryTimestamp(event.getDeliveryTimestamp())
                .templateVariables(Map.of(
                        "customerName", event.getCustomerId(),
                        "deliveryCity", event.getDeliveryCity(),
                        "deliveryState", event.getDeliveryState(),
                        "trackingNumber", event.getTrackingNumber()
                ))
                .build();

        try {
            String requestBody = objectMapper.writeValueAsString(request);
            log.debug("Notification API request: {}", requestBody);

            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofMillis(timeoutMs))
                    .build();

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(notificationApiUrl))
                    .timeout(Duration.ofMillis(timeoutMs))
                    .header("Content-Type", "application/json")
                    .header("X-Source", "velvet-vine-webhook")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            HttpResponse<String> response = client.send(
                    httpRequest, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                log.info("✓ Delivery notification sent successfully. Response: {}",
                        response.body());
            } else {
                throw new DownstreamServiceException(
                        "NotificationAPI",
                        "Non-2xx response: " + response.statusCode()
                );
            }

        } catch (DownstreamServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to call Notification API", e);
            throw new DownstreamServiceException("NotificationAPI",
                    "Request failed: " + e.getMessage(), e);
        }
    }

    @Recover
    public void recoverNotification(DownstreamServiceException ex, DeliveryEvent event) {
        log.error("""
                ╔══════════════════════════════════════════════════════════
                ║ NOTIFICATION SERVICE EXHAUSTED ALL RETRIES
                ║ Customer:  {}
                ║ Email:     {}
                ║ Tracking:  {}
                ║ Error:     {}
                ║ Action:    Manual notification required
                ╚══════════════════════════════════════════════════════════
                """,
                event.getCustomerId(),
                event.getRecipientEmail(),
                event.getTrackingNumber(),
                ex.getMessage()
        );
    }

    @Recover
    public void recoverNotification(IOException ex, DeliveryEvent event) {
        log.error("Notification service I/O failure after retries for '{}': {}",
                event.getRecipientEmail(), ex.getMessage());
    }
}