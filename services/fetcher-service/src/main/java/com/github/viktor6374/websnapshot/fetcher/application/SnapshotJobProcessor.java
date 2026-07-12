package com.github.viktor6374.websnapshot.fetcher.application;

import com.github.viktor6374.websnapshot.fetcher.domain.PageFetchException;
import com.github.viktor6374.websnapshot.fetcher.infrastructure.metrics.FetcherMetrics;
import com.github.viktor6374.websnapshot.messaging.api.dto.CompleteSnapshotJobRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.FailSnapshotJobRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.ProcessSnapshotJobRequest;
import com.github.viktor6374.websnapshot.messaging.api.port.SnapshotPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class SnapshotJobProcessor {

    private static final Logger log = LoggerFactory.getLogger(SnapshotJobProcessor.class);

    private final WebPageFetcher webPageFetcher;
    private final SnapshotPort snapshotPort;
    private final FetcherMetrics fetcherMetrics;

    public SnapshotJobProcessor(WebPageFetcher webPageFetcher,
                                SnapshotPort snapshotPort,
                                FetcherMetrics fetcherMetrics) {
        this.webPageFetcher = webPageFetcher;
        this.snapshotPort = snapshotPort;
        this.fetcherMetrics = fetcherMetrics;
    }

    public void process(ProcessSnapshotJobRequest job) {
        log.info("Processing snapshot job {} for url={}", job.id(), job.url());
        try {
            String html = fetcherMetrics.recordDownload(() -> webPageFetcher.fetchHtml(job.url()));
            try {
                snapshotPort.completeSnapshotJob(
                        job.id(),
                        new CompleteSnapshotJobRequest(html, Instant.now())
                );
                fetcherMetrics.recordCompleted();
                log.info("Snapshot job {} completed successfully", job.id());
            } catch (Exception completionException) {
                reportFailure(job.id(), "Failed to report completion: " + completionException.getMessage());
            }
        } catch (Exception fetchException) {
            reportFailure(job.id(), fetchException.getMessage());
        }
    }

    private void reportFailure(UUID jobId, String errorMessage) {
        log.error("Snapshot job {} failed: {}", jobId, errorMessage);
        try {
            snapshotPort.failSnapshotJob(jobId, new FailSnapshotJobRequest(errorMessage));
            fetcherMetrics.recordFailed();
        } catch (Exception reportException) {
            log.error(
                    "event=snapshot_failure_report_failed jobId={} errorMessage={} reason={}",
                    jobId,
                    errorMessage,
                    reportException.getMessage(),
                    reportException
            );
            fetcherMetrics.recordFailed();
        }
    }
}
