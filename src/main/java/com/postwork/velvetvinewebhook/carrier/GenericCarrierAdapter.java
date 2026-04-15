package com.postwork.velvetvinewebhook.carrier;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.postwork.velvetvinewebhook.model.payload.ShippingWebhookPayload;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class GenericCarrierAdapter implements CarrierAdapter {

    private final ObjectMapper objectMapper;

    @Override
    public String getCarrierCode() {
        return "generic";
    }

    @Override
    public ShippingWebhookPayload normalize(Map<String, Object> rawPayload) {
        log.debug("Normalizing generic carrier payload");
        // Generic carrier uses our standard schema directly
        return objectMapper.convertValue(rawPayload, ShippingWebhookPayload.class);
    }

}