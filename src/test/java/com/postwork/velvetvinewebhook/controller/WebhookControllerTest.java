package com.postwork.velvetvinewebhook.controller;

import com.postwork.velvetvinewebhook.util.HmacSignatureUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WebhookControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private HmacSignatureUtil hmacSignatureUtil;

    private String deliveredPayload;
    private String inTransitPayload;

    @BeforeEach
    void setUp() {
        deliveredPayload = """
                {
                  "tracking_number": "TRK-DEMO-12345",
                  "carrier": "generic",
                  "order_id": "ORD-TEST-001",
                  "recipient_email": "test@velvetvine.com",
                  "webhook_id": "WH-001",
                  "issued_at": "%s",
                  "event": {
                    "event_type": "delivered",
                    "timestamp": "2024-06-15T14:30:00Z",
                    "description": "Package delivered to recipient",
                    "carrier_code": "generic",
                    "location": {
                      "street": "123 Oak Lane",
                      "city": "Beverly Hills",
                      "state": "CA",
                      "zip": "90210",
                      "country": "US"
                    }
                  },
                  "delivery_address": {
                    "street": "123 Oak Lane",
                    "city": "Beverly Hills",
                    "state": "CA",
                    "zip": "90210",
                    "country": "US"
                  }
                }
                """.formatted(Instant.now().toString());

        inTransitPayload = """
                {
                  "tracking_number": "TRK-DEMO-99999",
                  "carrier": "generic",
                  "order_id": "ORD-TEST-002",
                  "recipient_email": "bob@example.com",
                  "webhook_id": "WH-002",
                  "issued_at": "%s",
                  "event": {
                    "event_type": "in_transit",
                    "timestamp": "2024-06-15T10:00:00Z",
                    "description": "Package in transit",
                    "carrier_code": "generic",
                    "location": {
                      "city": "Los Angeles",
                      "state": "CA",
                      "country": "US"
                    }
                  }
                }
                """.formatted(Instant.now().toString());
    }

    @Test
    @DisplayName("Should process delivered webhook successfully")
    void shouldProcessDeliveredWebhook() throws Exception {
        byte[] payloadBytes = deliveredPayload.getBytes(StandardCharsets.UTF_8);
        String signature = hmacSignatureUtil.computeSignature(payloadBytes);

        mockMvc.perform(post("/webhooks/shipping")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(deliveredPayload)
                        .header("X-Webhook-Signature", signature))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACKNOWLEDGED"))
                .andExpect(jsonPath("$.trackingNumber").value("TRK-DEMO-12345"))
                .andExpect(jsonPath("$.customerId").value("CUST-VV-9001"))
                .andExpect(jsonPath("$.eventType").value("delivered"));
    }

    @Test
    @DisplayName("Should ignore in-transit event")
    void shouldIgnoreInTransitEvent() throws Exception {
        byte[] payloadBytes = inTransitPayload.getBytes(StandardCharsets.UTF_8);
        String signature = hmacSignatureUtil.computeSignature(payloadBytes);

        mockMvc.perform(post("/webhooks/shipping")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(inTransitPayload)
                        .header("X-Webhook-Signature", signature))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IGNORED"))
                .andExpect(jsonPath("$.eventType").value("in_transit"));
    }

    @Test
    @DisplayName("Should reject request with invalid signature")
    void shouldRejectInvalidSignature() throws Exception {
        mockMvc.perform(post("/webhooks/shipping")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(deliveredPayload)
                        .header("X-Webhook-Signature", "sha256=invalid_signature_here"))
                .andDo(print())
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value("ERROR"))
                .andExpect(jsonPath("$.errorCode").value("INVALID_SIGNATURE"));
    }

    @Test
    @DisplayName("Should reject request with missing signature")
    void shouldRejectMissingSignature() throws Exception {
        mockMvc.perform(post("/webhooks/shipping")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(deliveredPayload))
                .andDo(print())
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("INVALID_SIGNATURE"));
    }

    @Test
    @DisplayName("Should reject malformed JSON payload")
    void shouldRejectMalformedJson() throws Exception {
        String malformedJson = "{ this is not valid json !!!";
        byte[] payloadBytes = malformedJson.getBytes(StandardCharsets.UTF_8);
        String signature = hmacSignatureUtil.computeSignature(payloadBytes);

        mockMvc.perform(post("/webhooks/shipping")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(malformedJson)
                        .header("X-Webhook-Signature", signature))
                .andDo(print())
                .andExpect(status().isBadRequest());
    }
}