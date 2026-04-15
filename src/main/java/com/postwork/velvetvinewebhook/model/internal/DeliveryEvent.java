package com.postwork.velvetvinewebhook.model.internal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryEvent {

    private String trackingNumber;
    private String customerId;
    private String orderId;
    private Instant deliveryTimestamp;
    private String carrier;
    private String recipientEmail;
    private String deliveryCity;
    private String deliveryState;
    private String webhookId;
    private Instant processedAt;
}