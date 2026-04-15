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
public class LoyaltyRequest {

    private String customerId;
    private String trackingNumber;
    private String orderId;
    private String eventType;
    private int pointsToAward;
    private Instant deliveryTimestamp;
    private String source;
}