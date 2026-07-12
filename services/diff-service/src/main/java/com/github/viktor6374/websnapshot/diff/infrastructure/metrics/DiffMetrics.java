package com.github.viktor6374.websnapshot.diff.infrastructure.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

@Component
public class DiffMetrics {

    private final Timer computeTimer;

    public DiffMetrics(MeterRegistry meterRegistry) {
        this.computeTimer = Timer.builder("diff.compute.duration")
                .description("Snapshot diff computation duration")
                .register(meterRegistry);
    }

    public <T> T recordCompute(Supplier<T> supplier) {
        return computeTimer.record(supplier);
    }
}
