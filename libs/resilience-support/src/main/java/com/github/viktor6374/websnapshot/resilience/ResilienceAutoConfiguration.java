package com.github.viktor6374.websnapshot.resilience;

import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.micrometer.tagged.TaggedCircuitBreakerMetrics;
import io.github.resilience4j.micrometer.tagged.TaggedBulkheadMetrics;
import io.github.resilience4j.micrometer.tagged.TaggedRetryMetrics;
import io.github.resilience4j.micrometer.tagged.TaggedTimeLimiterMetrics;
import io.github.resilience4j.bulkhead.BulkheadRegistry;
import io.github.resilience4j.retry.RetryRegistry;
import io.github.resilience4j.timelimiter.TimeLimiterRegistry;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

@AutoConfiguration
@ComponentScan(basePackageClasses = ResilienceCallExecutor.class)
public class ResilienceAutoConfiguration {

    @Bean(destroyMethod = "shutdown")
    public ScheduledExecutorService resilienceTimeLimiterScheduler() {
        return Executors.newScheduledThreadPool(
                Math.max(2, Runtime.getRuntime().availableProcessors()),
                runnable -> {
                    Thread thread = new Thread(runnable, "resilience-timelimiter");
                    thread.setDaemon(true);
                    return thread;
                }
        );
    }

    @Bean
    @ConditionalOnBean(MeterRegistry.class)
    public ResilienceMicrometerBinder resilienceMicrometerBinder(MeterRegistry meterRegistry,
                                                                 CircuitBreakerRegistry circuitBreakerRegistry,
                                                                 RetryRegistry retryRegistry,
                                                                 TimeLimiterRegistry timeLimiterRegistry,
                                                                 BulkheadRegistry bulkheadRegistry) {
        return new ResilienceMicrometerBinder(
                meterRegistry,
                circuitBreakerRegistry,
                retryRegistry,
                timeLimiterRegistry,
                bulkheadRegistry
        );
    }

    static class ResilienceMicrometerBinder {

        private final MeterRegistry meterRegistry;
        private final CircuitBreakerRegistry circuitBreakerRegistry;
        private final RetryRegistry retryRegistry;
        private final TimeLimiterRegistry timeLimiterRegistry;
        private final BulkheadRegistry bulkheadRegistry;

        ResilienceMicrometerBinder(MeterRegistry meterRegistry,
                                   CircuitBreakerRegistry circuitBreakerRegistry,
                                   RetryRegistry retryRegistry,
                                   TimeLimiterRegistry timeLimiterRegistry,
                                   BulkheadRegistry bulkheadRegistry) {
            this.meterRegistry = meterRegistry;
            this.circuitBreakerRegistry = circuitBreakerRegistry;
            this.retryRegistry = retryRegistry;
            this.timeLimiterRegistry = timeLimiterRegistry;
            this.bulkheadRegistry = bulkheadRegistry;
        }

        @PostConstruct
        void bind() {
            TaggedCircuitBreakerMetrics.ofCircuitBreakerRegistry(circuitBreakerRegistry).bindTo(meterRegistry);
            TaggedRetryMetrics.ofRetryRegistry(retryRegistry).bindTo(meterRegistry);
            TaggedTimeLimiterMetrics.ofTimeLimiterRegistry(timeLimiterRegistry).bindTo(meterRegistry);
            TaggedBulkheadMetrics.ofBulkheadRegistry(bulkheadRegistry).bindTo(meterRegistry);
        }
    }
}
