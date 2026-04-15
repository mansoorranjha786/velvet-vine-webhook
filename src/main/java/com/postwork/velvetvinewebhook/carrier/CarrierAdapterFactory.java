package com.postwork.velvetvinewebhook.carrier;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@Slf4j
public class CarrierAdapterFactory {

    private final Map<String, CarrierAdapter> adapters;

    public CarrierAdapterFactory(List<CarrierAdapter> adapterList) {
        this.adapters = adapterList.stream()
                .collect(Collectors.toMap(
                        CarrierAdapter::getCarrierCode,
                        Function.identity()
                ));
        log.info("Registered carrier adapters: {}", adapters.keySet());
    }

    /**
     * Returns the appropriate adapter for a given carrier code,
     * falling back to generic if no specific adapter exists.
     */
    public CarrierAdapter getAdapter(String carrierCode) {
        if (carrierCode == null) {
            log.warn("No carrier code provided, using generic adapter");
            return adapters.get("generic");
        }
        CarrierAdapter adapter = adapters.getOrDefault(
                carrierCode.toLowerCase(), adapters.get("generic"));
        log.debug("Using adapter '{}' for carrier '{}'",
                adapter.getCarrierCode(), carrierCode);
        return adapter;
    }
}