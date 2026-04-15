package com.postwork.velvetvinewebhook.model.internal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationRequest {

    private String customerId;
    private String recipientEmail;
    private String notificationType;
    private String trackingNumber;
    private String orderId;
    private Instant deliveryTimestamp;
    private Map<String, String> templateVariables;
}