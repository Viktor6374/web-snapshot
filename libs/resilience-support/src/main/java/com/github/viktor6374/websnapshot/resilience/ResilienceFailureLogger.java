package com.github.viktor6374.websnapshot.resilience;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ResilienceFailureLogger {

    private static final Logger log = LoggerFactory.getLogger(ResilienceFailureLogger.class);

    private final String serviceName;

    public ResilienceFailureLogger(@Value("${spring.application.name:unknown-service}") String serviceName) {
        this.serviceName = serviceName;
    }

    public void logFailure(String url, int attempts, Throwable cause) {
        String reason = cause != null ? cause.getMessage() : "unknown";
        log.error(
                "event=remote_call_failed service={} url={} attempts={} reason={}",
                serviceName,
                url,
                attempts,
                reason,
                cause
        );
    }
}
