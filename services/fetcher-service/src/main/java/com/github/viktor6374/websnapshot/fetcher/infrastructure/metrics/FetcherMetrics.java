package com.github.viktor6374.websnapshot.fetcher.infrastructure.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.util.concurrent.ThreadPoolExecutor;
import java.util.function.Supplier;

@Component
public class FetcherMetrics {

    private final Counter jobsCompleted;
    private final Counter jobsFailed;
    private final Timer downloadTimer;

    public FetcherMetrics(MeterRegistry meterRegistry, ThreadPoolExecutor snapshotJobExecutor) {
        this.jobsCompleted = Counter.builder("fetcher.jobs.completed")
                .description("Successfully processed snapshot jobs")
                .register(meterRegistry);
        this.jobsFailed = Counter.builder("fetcher.jobs.failed")
                .description("Failed snapshot job processing attempts")
                .register(meterRegistry);
        this.downloadTimer = Timer.builder("fetcher.download.duration")
                .description("External page download duration")
                .register(meterRegistry);
        Gauge.builder("fetcher.queue.size", snapshotJobExecutor, executor -> executor.getQueue().size())
                .description("Queued snapshot jobs waiting for worker threads")
                .register(meterRegistry);
    }

    public <T> T recordDownload(Supplier<T> supplier) {
        return downloadTimer.record(supplier);
    }

    public void recordCompleted() {
        jobsCompleted.increment();
    }

    public void recordFailed() {
        jobsFailed.increment();
    }
}
