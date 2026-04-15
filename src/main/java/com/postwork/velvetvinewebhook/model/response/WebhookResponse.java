package com.postwork.velvetvinewebhook.model.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class WebhookResponse {

    private String status;
    private String message;
    private String trackingNumber;
    private String customerId;
    private String webhookId;
    private Instant processedAt;
    private String eventType;
    private String errorCode;

    public static WebhookResponse acknowledged(String trackingNumber,
                                               String customerId,
                                               String webhookId,
                                               String eventType) {
        return WebhookResponse.builder()
                .status("ACKNOWLEDGED")
                .message("Webhook received and processed successfully")
                .trackingNumber(trackingNumber)
                .customerId(customerId)
                .webhookId(webhookId)
                .eventType(eventType)
                .processedAt(Instant.now())
                .build();
    }

    public static WebhookResponse ignored(String trackingNumber,
                                          String eventType,
                                          String webhookId) {
        return WebhookResponse.builder()
                .status("IGNORED")
                .message("Event type '" + eventType + "' does not require processing")
                .trackingNumber(trackingNumber)
                .webhookId(webhookId)
                .eventType(eventType)
                .processedAt(Instant.now())
                .build();
    }

    public static WebhookResponse error(String errorCode, String message) {
        return WebhookResponse.builder()
                .status("ERROR")
                .errorCode(errorCode)
                .message(message)
                .processedAt(Instant.now())
                .build();
    }
}