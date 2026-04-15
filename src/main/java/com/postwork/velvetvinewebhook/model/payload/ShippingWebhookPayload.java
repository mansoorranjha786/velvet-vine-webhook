package com.postwork.velvetvinewebhook.model.payload;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ShippingWebhookPayload {

    @NotBlank(message = "Tracking number is required")
    @JsonProperty("tracking_number")
    private String trackingNumber;

    @NotBlank(message = "Carrier is required")
    @JsonProperty("carrier")
    private String carrier;

    @NotNull(message = "Event data is required")
    @Valid
    @JsonProperty("event")
    private TrackingEvent event;

    @JsonProperty("recipient_email")
    private String recipientEmail;

    @JsonProperty("order_id")
    private String orderId;

    @JsonProperty("webhook_id")
    private String webhookId;

    @JsonProperty("issued_at")
    private String issuedAt;

    @JsonProperty("delivery_address")
    private Address deliveryAddress;

    @JsonProperty("metadata")
    private java.util.Map<String, Object> metadata;
}