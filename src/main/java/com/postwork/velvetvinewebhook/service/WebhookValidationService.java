package com.postwork.velvetvinewebhook.service;


import com.postwork.velvetvinewebhook.exception.InvalidSignatureException;
import com.postwork.velvetvinewebhook.util.HmacSignatureUtil;
import com.postwork.velvetvinewebhook.util.TimestampUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class WebhookValidationService {

    private final HmacSignatureUtil hmacSignatureUtil;
    private final TimestampUtil timestampUtil;

    @Value("${webhook.signature.tolerance-seconds}")
    private long toleranceSeconds;

    /**
     * Full validation pipeline:
     * 1. Signature verification (HMAC)
     * 2. Replay attack prevention (timestamp tolerance)
     *
     * @param rawBody           raw request body bytes (must be preserved)
     * @param receivedSignature signature from request header
     * @param issuedAt          webhook issued-at timestamp
     */
    public void validate(byte[] rawBody, String receivedSignature, String issuedAt) {
        log.info("Starting webhook validation pipeline");

        // Step 1: Verify HMAC signature
        validateSignature(rawBody, receivedSignature);

        // Step 2: Replay attack prevention
        validateTimestamp(issuedAt);

        log.info("Webhook validation passed successfully");
    }

    private void validateSignature(byte[] rawBody, String receivedSignature) {
        log.debug("Validating HMAC signature");
        hmacSignatureUtil.verifySignature(rawBody, receivedSignature);
    }

    private void validateTimestamp(String issuedAt) {
        if (!timestampUtil.isWithinTolerance(issuedAt, toleranceSeconds)) {
            throw new InvalidSignatureException(
                    String.format(
                            "Webhook timestamp is outside acceptable window (%ds). " +
                                    "Possible replay attack detected.", toleranceSeconds)
            );
        }
        log.debug("Timestamp validation passed");
    }
}