package com.postwork.velvetvinewebhook.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.RetryListener;
import org.springframework.retry.annotation.EnableRetry;

import lombok.extern.slf4j.Slf4j;
import org.springframework.retry.RetryCallback;
import org.springframework.retry.RetryContext;

@Configuration
@EnableRetry
@Slf4j
public class RetryConfig {

    @Bean
    public RetryListener retryListener() {
        return new RetryListener() {
            @Override
            public <T, E extends Throwable> boolean open(
                    RetryContext context,
                    RetryCallback<T, E> callback) {
                log.debug("Retry operation starting: {}", context.getAttribute("context.name"));
                return true;
            }

            @Override
            public <T, E extends Throwable> void onError(
                    RetryContext context,
                    RetryCallback<T, E> callback,
                    Throwable throwable) {
                log.warn("Retry attempt {} failed: {}",
                        context.getRetryCount(), throwable.getMessage());
            }

            @Override
            public <T, E extends Throwable> void close(
                    RetryContext context,
                    RetryCallback<T, E> callback,
                    Throwable throwable) {
                if (throwable != null) {
                    log.error("Retry operation closed with error after {} attempts: {}",
                            context.getRetryCount(), throwable.getMessage());
                } else {
                    log.debug("Retry operation completed successfully after {} attempts",
                            context.getRetryCount());
                }
            }
        };
    }
}