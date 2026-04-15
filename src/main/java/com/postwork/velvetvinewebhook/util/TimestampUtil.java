package com.postwork.velvetvinewebhook.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

@Component
@Slf4j
public class TimestampUtil {

    // Ordered list of formats to attempt parsing
    private static final List<DateTimeFormatter> FORMATTERS = List.of(
            DateTimeFormatter.ISO_OFFSET_DATE_TIME,
            DateTimeFormatter.ISO_ZONED_DATE_TIME,
            DateTimeFormatter.ISO_INSTANT,
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssZ"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z")
    );

    /**
     * Parses a timestamp string into an Instant using multiple format strategies.
     *
     * @param timestampStr the raw timestamp string
     * @return parsed Instant
     */
    public Instant parseTimestamp(String timestampStr) {
        if (timestampStr == null || timestampStr.isBlank()) {
            log.warn("Empty timestamp received, defaulting to now");
            return Instant.now();
        }

        // Try direct Instant parsing first
        try {
            return Instant.parse(timestampStr);
        } catch (DateTimeParseException ignored) {
            log.debug("Direct Instant parse failed, trying formatters");
        }

        // Try each formatter
        for (DateTimeFormatter formatter : FORMATTERS) {
            try {
                ZonedDateTime zdt = ZonedDateTime.parse(timestampStr, formatter);
                return zdt.toInstant();
            } catch (DateTimeParseException ignored) {
                // Try next formatter
            }
        }

        log.warn("Could not parse timestamp '{}', defaulting to now", timestampStr);
        return Instant.now();
    }

    /**
     * Checks if a webhook timestamp is within acceptable replay-attack window.
     *
     * @param issuedAt         the timestamp from the webhook
     * @param toleranceSeconds maximum allowed age in seconds
     * @return true if within tolerance
     */
    public boolean isWithinTolerance(String issuedAt, long toleranceSeconds) {
        if (issuedAt == null || issuedAt.isBlank()) {
            log.warn("No issuedAt timestamp for replay check — allowing through");
            return true;
        }
        Instant webhookTime = parseTimestamp(issuedAt);
        Instant now = Instant.now();
        long ageSeconds = now.getEpochSecond() - webhookTime.getEpochSecond();
        log.debug("Webhook age: {} seconds (tolerance: {}s)", ageSeconds, toleranceSeconds);
        return Math.abs(ageSeconds) <= toleranceSeconds;
    }
}