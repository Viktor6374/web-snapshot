package com.github.viktor6374.websnapshot.fetcher.infrastructure.config;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Component
public class ThreadPoolShutdownManager {

    private static final Logger log = LoggerFactory.getLogger(ThreadPoolShutdownManager.class);

    private final ThreadPoolExecutor snapshotJobExecutor;
    private final long shutdownTimeoutSeconds;

    public ThreadPoolShutdownManager(ThreadPoolExecutor snapshotJobExecutor,
                                     @Value("${app.executor.shutdown-timeout-seconds:30}") long shutdownTimeoutSeconds) {
        this.snapshotJobExecutor = snapshotJobExecutor;
        this.shutdownTimeoutSeconds = shutdownTimeoutSeconds;
    }

    @PreDestroy
    void shutdownGracefully() {
        snapshotJobExecutor.shutdown();
        try {
            if (!snapshotJobExecutor.awaitTermination(shutdownTimeoutSeconds, TimeUnit.SECONDS)) {
                log.warn("Snapshot job executor did not terminate in {}s, forcing shutdown", shutdownTimeoutSeconds);
                snapshotJobExecutor.shutdownNow();
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            snapshotJobExecutor.shutdownNow();
        }
    }
}
