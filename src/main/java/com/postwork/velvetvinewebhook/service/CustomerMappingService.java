package com.postwork.velvetvinewebhook.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
@Slf4j
public class CustomerMappingService {

    /**
     * Mock in-memory customer mapping:
     * In production, this would query a database or customer API.
     * <p>
     * Keyed by: orderId | email | trackingNumber (priority order)
     */
    private static final Map<String, String> CUSTOMER_MAP = new HashMap<>();

    static {
        // Mock data: order_id -> customer_id
        CUSTOMER_MAP.put("ORD-001", "CUST-VV-1001");
        CUSTOMER_MAP.put("ORD-002", "CUST-VV-1002");
        CUSTOMER_MAP.put("ORD-003", "CUST-VV-1003");
        CUSTOMER_MAP.put("ORD-TEST-001", "CUST-VV-9001");
        CUSTOMER_MAP.put("ORD-TEST-002", "CUST-VV-9002");

        // Mock data: email -> customer_id
        CUSTOMER_MAP.put("alice@example.com", "CUST-VV-1001");
        CUSTOMER_MAP.put("bob@example.com", "CUST-VV-1002");
        CUSTOMER_MAP.put("carol@example.com", "CUST-VV-1003");
        CUSTOMER_MAP.put("test@velvetvine.com", "CUST-VV-9001");

        // Mock data: tracking_number -> customer_id (fallback)
        CUSTOMER_MAP.put("1Z999AA10123456784", "CUST-VV-1001");
        CUSTOMER_MAP.put("9400111899223397862400", "CUST-VV-1002");
        CUSTOMER_MAP.put("TRK-DEMO-12345", "CUST-VV-9001");
    }

    /**
     * Resolves customer ID using a priority chain:
     * 1. Order ID
     * 2. Recipient email
     * 3. Tracking number
     * 4. Generated fallback ID
     *
     * @param orderId        order identifier
     * @param recipientEmail recipient email address
     * @param trackingNumber package tracking number
     * @return resolved customer ID
     */
    public String resolveCustomerId(String orderId,
                                    String recipientEmail,
                                    String trackingNumber) {
        // Priority 1: Order ID
        if (orderId != null && !orderId.isBlank()) {
            Optional<String> byOrder = Optional.ofNullable(CUSTOMER_MAP.get(orderId));
            if (byOrder.isPresent()) {
                log.debug("Customer resolved by orderId '{}': {}", orderId, byOrder.get());
                return byOrder.get();
            }
        }

        // Priority 2: Email
        if (recipientEmail != null && !recipientEmail.isBlank()) {
            Optional<String> byEmail = Optional.ofNullable(
                    CUSTOMER_MAP.get(recipientEmail.toLowerCase()));
            if (byEmail.isPresent()) {
                log.debug("Customer resolved by email '{}': {}", recipientEmail, byEmail.get());
                return byEmail.get();
            }
        }

        // Priority 3: Tracking number
        if (trackingNumber != null && !trackingNumber.isBlank()) {
            Optional<String> byTracking = Optional.ofNullable(CUSTOMER_MAP.get(trackingNumber));
            if (byTracking.isPresent()) {
                log.debug("Customer resolved by tracking '{}': {}",
                        trackingNumber, byTracking.get());
                return byTracking.get();
            }
        }

        // Fallback: Generate a deterministic anonymous ID
        assert trackingNumber != null;
        String fallbackId = "CUST-UNKNOWN-" + Math.abs(trackingNumber.hashCode() % 9999);
        log.warn("Customer not found for tracking '{}' — using fallback ID: {}",
                trackingNumber, fallbackId);
        return fallbackId;
    }
}