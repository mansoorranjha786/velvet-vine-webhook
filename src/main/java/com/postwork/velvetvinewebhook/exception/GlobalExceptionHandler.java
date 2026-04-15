package com.postwork.velvetvinewebhook.exception;

import com.postwork.velvetvinewebhook.model.response.WebhookResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(InvalidSignatureException.class)
    public ResponseEntity<WebhookResponse> handleInvalidSignature(
            InvalidSignatureException ex) {
        log.warn("Signature validation failed: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(WebhookResponse.error("INVALID_SIGNATURE", ex.getMessage()));
    }

    @ExceptionHandler(PayloadParsingException.class)
    public ResponseEntity<WebhookResponse> handlePayloadParsing(
            PayloadParsingException ex) {
        log.error("Payload parsing error: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(WebhookResponse.error("INVALID_PAYLOAD", ex.getMessage()));
    }

    @ExceptionHandler(DownstreamServiceException.class)
    public ResponseEntity<WebhookResponse> handleDownstreamService(
            DownstreamServiceException ex) {
        log.error("Downstream service '{}' failed: {}", ex.getServiceName(), ex.getMessage());
        // Return 200 to prevent carrier from retrying — we handle retries internally
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(WebhookResponse.error(
                        "DOWNSTREAM_FAILURE",
                        "Webhook received but downstream processing failed: " + ex.getMessage()
                ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<WebhookResponse> handleValidation(
            MethodArgumentNotValidException ex) {
        String errors = ex.getBindingResult().getFieldErrors()
                .stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));
        log.warn("Validation failed: {}", errors);
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(WebhookResponse.error("VALIDATION_FAILED", errors));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<WebhookResponse> handleUnreadableMessage(
            HttpMessageNotReadableException ex) {
        log.warn("Malformed JSON payload received");
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(WebhookResponse.error("MALFORMED_JSON",
                        "Request body is malformed or not valid JSON"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<WebhookResponse> handleGeneral(Exception ex) {
        log.error("Unexpected error processing webhook", ex);
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(WebhookResponse.error("INTERNAL_ERROR",
                        "An unexpected error occurred"));
    }
}