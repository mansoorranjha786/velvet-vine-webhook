package com.postwork.velvetvinewebhook.service;


import com.postwork.velvetvinewebhook.exception.InvalidSignatureException;
import com.postwork.velvetvinewebhook.util.HmacSignatureUtil;
import com.postwork.velvetvinewebhook.util.TimestampUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WebhookValidationServiceTest {

    @Mock
    private HmacSignatureUtil hmacSignatureUtil;

    @Mock
    private TimestampUtil timestampUtil;

    @InjectMocks
    private WebhookValidationService validationService;

    @Test
    @DisplayName("Should pass validation with valid signature and fresh timestamp")
    void shouldPassValidation() {
        byte[] body = "test payload".getBytes(StandardCharsets.UTF_8);
        String signature = "valid-sig";
        String issuedAt = Instant.now().toString();

        doNothing().when(hmacSignatureUtil).verifySignature(any(), any());
        when(timestampUtil.isWithinTolerance(any(), anyLong())).thenReturn(true);

        // Inject tolerance seconds via reflection or use @Value workaround
        assertDoesNotThrow(() -> validationService.validate(body, signature, issuedAt));
    }

    @Test
    @DisplayName("Should throw on invalid signature")
    void shouldThrowOnInvalidSignature() {
        byte[] body = "test".getBytes(StandardCharsets.UTF_8);

        doThrow(new InvalidSignatureException("Signature mismatch"))
                .when(hmacSignatureUtil).verifySignature(any(), any());

        assertThrows(InvalidSignatureException.class,
                () -> validationService.validate(body, "bad-sig", null));
    }
}