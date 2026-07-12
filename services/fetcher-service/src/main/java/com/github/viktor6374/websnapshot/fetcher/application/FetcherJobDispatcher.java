package com.github.viktor6374.websnapshot.fetcher.application;

import com.github.viktor6374.websnapshot.messaging.api.dto.ProcessSnapshotJobRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;

@Service
public class FetcherJobDispatcher {

    private static final Logger log = LoggerFactory.getLogger(FetcherJobDispatcher.class);

    private final ThreadPoolExecutor snapshotJobExecutor;
    private final SnapshotJobProcessor snapshotJobProcessor;
    private final Set<java.util.UUID> inFlightJobIds = ConcurrentHashMap.newKeySet();

    public FetcherJobDispatcher(ThreadPoolExecutor snapshotJobExecutor,
                              SnapshotJobProcessor snapshotJobProcessor) {
        this.snapshotJobExecutor = snapshotJobExecutor;
        this.snapshotJobProcessor = snapshotJobProcessor;
    }

    public void submit(ProcessSnapshotJobRequest job) {
        if (!inFlightJobIds.add(job.id())) {
            log.warn("Snapshot job {} is already being processed, skipping duplicate submission", job.id());
            return;
        }

        log.info("Enqueue snapshot job {} (active={}, queued={})",
                job.id(),
                snapshotJobExecutor.getActiveCount(),
                snapshotJobExecutor.getQueue().size());

        try {
            snapshotJobExecutor.execute(() -> {
                try {
                    snapshotJobProcessor.process(job);
                } finally {
                    inFlightJobIds.remove(job.id());
                }
            });
        } catch (RejectedExecutionException exception) {
            inFlightJobIds.remove(job.id());
            throw new JobQueueFullException(job.id());
        }
    }
}
