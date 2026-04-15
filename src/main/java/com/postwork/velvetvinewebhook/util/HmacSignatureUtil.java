package com.postwork.velvetvinewebhook.util;


import com.postwork.velvetvinewebhook.exception.InvalidSignatureException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Component
@Slf4j
public class HmacSignatureUtil {

    @Value("${webhook.signature.secret}")
    private String webhookSecret;

    @Value("${webhook.signature.algorithm}")
    private String algorithm;

    /**
     * Computes HMAC signature for the given payload body.
     *
     * @param payload raw request body bytes
     * @return hex-encoded HMAC signature
     */
    public String computeSignature(byte[] payload) {
        try {
            Mac mac = Mac.getInstance(algorithm);
            SecretKeySpec secretKey = new SecretKeySpec(
                    webhookSecret.getBytes(StandardCharsets.UTF_8),
                    algorithm
            );
            mac.init(secretKey);
            byte[] hmacBytes = mac.doFinal(payload);
            return HexFormat.of().formatHex(hmacBytes);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            log.error("Failed to compute HMAC signature", e);
            throw new RuntimeException("Signature computation failed", e);
        }
    }

    /**
     * Verifies that the provided signature matches the computed signature
     * using a constant-time comparison to prevent timing attacks.
     *
     * @param payload           raw request body bytes
     * @param receivedSignature the signature from the webhook header
     */
    public void verifySignature(byte[] payload, String receivedSignature) {
        if (receivedSignature == null || receivedSignature.isBlank()) {
            throw new InvalidSignatureException(
                    "Missing webhook signature header");
        }

        // Strip prefix if present (e.g., "sha256=abc123")
        String normalizedReceived = stripPrefix(receivedSignature);
        String expectedSignature = computeSignature(payload);

        log.debug("Expected signature: {}", expectedSignature);
        log.debug("Received signature: {}", normalizedReceived);

        if (!constantTimeEquals(expectedSignature, normalizedReceived)) {
            throw new InvalidSignatureException(
                    "Webhook signature mismatch — payload may be tampered");
        }

        log.info("Signature verification passed");
    }

    /**
     * Constant-time string comparison to prevent timing attacks.
     */
    private boolean constantTimeEquals(String a, String b) {
        byte[] aBytes = a.getBytes(StandardCharsets.UTF_8);
        byte[] bBytes = b.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(aBytes, bBytes);
    }

    private String stripPrefix(String signature) {
        if (signature.contains("=")) {
            return signature.substring(signature.indexOf('=') + 1);
        }
        return signature;
    }
}