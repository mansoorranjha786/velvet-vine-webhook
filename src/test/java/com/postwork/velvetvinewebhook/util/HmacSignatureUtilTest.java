package com.postwork.velvetvinewebhook.util;

import com.postwork.velvetvinewebhook.exception.InvalidSignatureException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class HmacSignatureUtilTest {

    private HmacSignatureUtil util;

    @BeforeEach
    void setUp() {
        util = new HmacSignatureUtil();
        ReflectionTestUtils.setField(util, "webhookSecret",
                "velvet-vine-super-secret-key-2024");
        ReflectionTestUtils.setField(util, "algorithm", "HmacSHA256");
    }

    @Test
    @DisplayName("Should compute consistent HMAC signature")
    void shouldComputeConsistentSignature() {
        byte[] payload = "test payload".getBytes(StandardCharsets.UTF_8);
        String sig1 = util.computeSignature(payload);
        String sig2 = util.computeSignature(payload);
        assertEquals(sig1, sig2);
    }

    @Test
    @DisplayName("Should verify valid signature without throwing")
    void shouldVerifyValidSignature() {
        byte[] payload = "{\"tracking_number\":\"TRK-001\"}".getBytes(StandardCharsets.UTF_8);
        String signature = util.computeSignature(payload);
        assertDoesNotThrow(() -> util.verifySignature(payload, signature));
    }

    @Test
    @DisplayName("Should throw on tampered payload")
    void shouldThrowOnTamperedPayload() {
        byte[] original = "original payload".getBytes(StandardCharsets.UTF_8);
        String signature = util.computeSignature(original);
        byte[] tampered = "tampered payload".getBytes(StandardCharsets.UTF_8);

        assertThrows(InvalidSignatureException.class,
                () -> util.verifySignature(tampered, signature));
    }

    @Test
    @DisplayName("Should throw on missing signature")
    void shouldThrowOnMissingSignature() {
        byte[] payload = "test".getBytes(StandardCharsets.UTF_8);
        assertThrows(InvalidSignatureException.class,
                () -> util.verifySignature(payload, null));
        assertThrows(InvalidSignatureException.class,
                () -> util.verifySignature(payload, ""));
    }

    @Test
    @DisplayName("Should handle sha256= prefix in signature")
    void shouldHandleSignaturePrefix() {
        byte[] payload = "test".getBytes(StandardCharsets.UTF_8);
        String rawSignature = util.computeSignature(payload);
        String prefixedSignature = "sha256=" + rawSignature;

        assertDoesNotThrow(() -> util.verifySignature(payload, prefixedSignature));
    }
}