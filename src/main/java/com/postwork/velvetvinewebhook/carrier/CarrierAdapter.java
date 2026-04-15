package com.postwork.velvetvinewebhook.carrier;


import com.postwork.velvetvinewebhook.model.payload.ShippingWebhookPayload;

/**
 * Strategy interface for carrier-specific parsing.
 * Implement this interface to support additional carriers.
 */
public interface CarrierAdapter {

    /**
     * Returns the carrier identifier this adapter handles.
     */
    String getCarrierCode();

    /**
     * Normalizes the raw payload map into a standardized ShippingWebhookPayload.
     */
    ShippingWebhookPayload normalize(java.util.Map<String, Object> rawPayload);

    /**
     * Returns the name of the signature header used by this carrier.
     */
    default String getSignatureHeader() {
        return "X-Webhook-Signature";
    }
}