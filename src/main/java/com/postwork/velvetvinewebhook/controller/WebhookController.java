package com.postwork.velvetvinewebhook.controller;


import com.postwork.velvetvinewebhook.model.response.WebhookResponse;
import com.postwork.velvetvinewebhook.service.WebhookOrchestrationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/webhooks")
@RequiredArgsConstructor
@Slf4j
public class WebhookController {

    private final WebhookOrchestrationService orchestrationService;

    @Value("${webhook.signature.header-name}")
    private String signatureHeaderName;

    /**
     * Primary webhook endpoint for the generic/default shipping carrier.
     * Accepts raw JSON body to preserve exact bytes for signature verification.
     *
     * @param rawBody   raw request body as string (Spring reads once)
     * @param signature HMAC signature from the carrier's header
     * @return acknowledgment or error response
     */
    @PostMapping(
            value = "/shipping",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<WebhookResponse> handleShippingWebhook(
            @RequestBody String rawBody,
            @RequestHeader(name = "X-Webhook-Signature", required = false)
            String signature) {

        log.info("Incoming webhook received — size: {} bytes", rawBody.length());
        log.debug("Raw payload: {}", rawBody);

        byte[] rawBytes = rawBody.getBytes(StandardCharsets.UTF_8);
        WebhookResponse response = orchestrationService.process(rawBytes, signature, rawBody);

        return ResponseEntity.ok(response);
    }

    /**
     * Carrier-specific endpoint for future expansion.
     * Allows different signature header names per carrier.
     *
     * @param carrierCode carrier identifier path variable
     * @param rawBody     raw request body
     * @param signature   signature header value
     */
    @PostMapping(
            value = "/shipping/{carrierCode}",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<WebhookResponse> handleCarrierSpecificWebhook(
            @PathVariable String carrierCode,
            @RequestBody String rawBody,
            @RequestHeader(name = "X-Webhook-Signature", required = false)
            String signature) {

        log.info("Carrier-specific webhook for '{}' — size: {} bytes",
                carrierCode, rawBody.length());

        byte[] rawBytes = rawBody.getBytes(StandardCharsets.UTF_8);
        WebhookResponse response = orchestrationService.process(rawBytes, signature, rawBody);

        return ResponseEntity.ok(response);
    }

    /**
     * Health/probe endpoint for the webhook listener.
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Velvet & Vine Webhook Middleware is running");
    }

    /**
     * Utility endpoint to generate a valid test signature.
     * REMOVE or SECURE this endpoint in production.
     */
    @PostMapping("/dev/sign")
    public ResponseEntity<String> generateSignature(
            @RequestBody String body,
            @RequestParam(defaultValue = "false") boolean devMode) {

        if (!devMode) {
            return ResponseEntity.badRequest().body(
                    "Set ?devMode=true to use this development utility");
        }

        // This is only for local testing convenience
        log.warn("DEV ENDPOINT: Generating signature for payload");
        return ResponseEntity.ok("Use HmacSignatureUtil.computeSignature() in tests");
    }
}