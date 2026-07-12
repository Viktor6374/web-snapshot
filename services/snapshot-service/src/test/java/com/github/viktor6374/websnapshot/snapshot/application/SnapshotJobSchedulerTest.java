package com.github.viktor6374.websnapshot.snapshot.application;

import com.github.viktor6374.websnapshot.messaging.api.dto.ProcessSnapshotJobRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.SnapshotJobDto;
import com.github.viktor6374.websnapshot.messaging.api.port.FetcherPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SnapshotJobSchedulerTest {

    @Mock
    private SnapshotJobService snapshotJobService;

    @Mock
    private FetcherPort fetcherPort;

    private SnapshotJobScheduler snapshotJobScheduler;

    @BeforeEach
    void setUp() {
        snapshotJobScheduler = new SnapshotJobScheduler(snapshotJobService, fetcherPort, 10, Duration.ofMinutes(30));
    }

    @Test
    void scheduleDueJobs_submitsClaimedJobsToFetcher() {
        UUID jobId = UUID.randomUUID();
        SnapshotJobDto job = new SnapshotJobDto(
                jobId,
                "https://example.com",
                "IN_PROGRESS",
                Instant.now(),
                Instant.now(),
                null,
                null,
                "PT1H",
                Instant.now(),
                null,
                true
        );
        when(snapshotJobService.claimSchedulableJobs(10)).thenReturn(List.of(job));

        snapshotJobScheduler.scheduleDueJobs();

        verify(fetcherPort).submitSnapshotJob(new ProcessSnapshotJobRequest(jobId, "https://example.com"));
    }

    @Test
    void scheduleDueJobs_marksJobFailedWhenFetcherSubmissionFails() {
        UUID jobId = UUID.randomUUID();
        SnapshotJobDto job = new SnapshotJobDto(
                jobId,
                "https://example.com",
                "IN_PROGRESS",
                Instant.now(),
                Instant.now(),
                null,
                null,
                "PT1H",
                Instant.now(),
                null,
                true
        );
        when(snapshotJobService.claimSchedulableJobs(10)).thenReturn(List.of(job));
        doThrow(new RuntimeException("fetcher down"))
                .when(fetcherPort).submitSnapshotJob(new ProcessSnapshotJobRequest(jobId, "https://example.com"));

        snapshotJobScheduler.scheduleDueJobs();

        verify(snapshotJobService).failJob(jobId, "Failed to submit to fetcher: fetcher down");
    }

    @Test
    void scheduleDueJobs_doesNothingWhenNoJobsClaimed() {
        when(snapshotJobService.claimSchedulableJobs(10)).thenReturn(List.of());

        snapshotJobScheduler.scheduleDueJobs();

        verifyNoInteractions(fetcherPort);
    }

    @Test
    void recoverStalledJobs_delegatesToService() {
        snapshotJobScheduler.recoverStalledJobs();

        verify(snapshotJobService).recoverStalledInProgressJobs(10, Duration.ofMinutes(30));
    }
}
