package com.github.viktor6374.websnapshot.snapshot.application;

import com.github.viktor6374.websnapshot.messaging.api.dto.ProcessSnapshotJobRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.SnapshotJobDto;
import com.github.viktor6374.websnapshot.messaging.api.port.FetcherPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

@Component
public class SnapshotJobScheduler {

    private static final Logger log = LoggerFactory.getLogger(SnapshotJobScheduler.class);

    private final SnapshotJobService snapshotJobService;
    private final FetcherPort fetcherPort;
    private final int batchSize;
    private final Duration inProgressTimeout;

    public SnapshotJobScheduler(SnapshotJobService snapshotJobService,
                                FetcherPort fetcherPort,
                                @Value("${app.dispatcher.batch-size:10}") int batchSize,
                                @Value("${app.dispatcher.in-progress-timeout:PT30M}") Duration inProgressTimeout) {
        this.snapshotJobService = snapshotJobService;
        this.fetcherPort = fetcherPort;
        this.batchSize = batchSize;
        this.inProgressTimeout = inProgressTimeout;
    }

    @Scheduled(fixedDelayString = "${app.dispatcher.poll-interval-ms:5000}")
    public void scheduleDueJobs() {
        List<SnapshotJobDto> claimedJobs = snapshotJobService.claimSchedulableJobs(batchSize);
        if (claimedJobs.isEmpty()) {
            return;
        }

        log.info("Scheduler claimed {} snapshot job(s) for processing", claimedJobs.size());
        for (SnapshotJobDto job : claimedJobs) {
            submitToFetcher(job);
        }
    }

    @Scheduled(fixedDelayString = "${app.dispatcher.stall-check-interval-ms:60000}")
    public void recoverStalledJobs() {
        snapshotJobService.recoverStalledInProgressJobs(batchSize, inProgressTimeout);
    }

    private void submitToFetcher(SnapshotJobDto job) {
        try {
            fetcherPort.submitSnapshotJob(new ProcessSnapshotJobRequest(job.id(), job.url()));
            log.info("Snapshot job {} submitted to fetcher-service", job.id());
        } catch (Exception exception) {
            log.error("Failed to submit snapshot job {} to fetcher-service", job.id(), exception);
            snapshotJobService.failJob(job.id(), "Failed to submit to fetcher: " + exception.getMessage());
        }
    }
}
