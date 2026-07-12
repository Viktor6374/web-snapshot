package com.github.viktor6374.websnapshot.snapshot.application;

import com.github.viktor6374.websnapshot.messaging.api.dto.CompleteSnapshotJobRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.CreateSnapshotJobRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.SnapshotJobDto;
import com.github.viktor6374.websnapshot.snapshot.domain.JobStatus;
import com.github.viktor6374.websnapshot.snapshot.domain.Snapshot;
import com.github.viktor6374.websnapshot.snapshot.domain.SnapshotJob;
import com.github.viktor6374.websnapshot.snapshot.infrastructure.persistence.SnapshotJobRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SnapshotJobServiceTest {

    @Mock
    private SnapshotJobRepository snapshotJobRepository;

    @Mock
    private SnapshotService snapshotService;

    @Mock
    private com.github.viktor6374.websnapshot.snapshot.infrastructure.metrics.SnapshotMetrics snapshotMetrics;

    private SnapshotJobService snapshotJobService;

    @BeforeEach
    void setUp() {
        snapshotJobService = new SnapshotJobService(
                snapshotJobRepository,
                snapshotService,
                snapshotMetrics,
                Duration.ofHours(1)
        );
    }

    @Test
    void createJob_setsPendingStatusWithDefaultInterval() {
        when(snapshotJobRepository.save(any(SnapshotJob.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SnapshotJobDto result = snapshotJobService.createJob(
                new CreateSnapshotJobRequest("https://example.com", null)
        );

        ArgumentCaptor<SnapshotJob> captor = ArgumentCaptor.forClass(SnapshotJob.class);
        verify(snapshotJobRepository).save(captor.capture());

        SnapshotJob savedJob = captor.getValue();
        assertThat(savedJob.getStatus()).isEqualTo(JobStatus.PENDING);
        assertThat(savedJob.getScanInterval()).isEqualTo("PT1H");
        assertThat(savedJob.isActive()).isTrue();
        assertThat(savedJob.getNextScanAt()).isNotNull();
        assertThat(result.scanInterval()).isEqualTo("PT1H");
        assertThat(result.active()).isTrue();
    }

    @Test
    void createJob_usesProvidedScanInterval() {
        when(snapshotJobRepository.save(any(SnapshotJob.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SnapshotJobDto result = snapshotJobService.createJob(
                new CreateSnapshotJobRequest("https://example.com", "PT5M")
        );

        assertThat(result.scanInterval()).isEqualTo("PT5M");
    }

    @Test
    void getJob_returnsExistingJob() {
        UUID id = UUID.randomUUID();
        SnapshotJob job = new SnapshotJob(
                id, "https://example.com", JobStatus.ACTIVE, "PT1H", Instant.now(), true
        );

        when(snapshotJobRepository.findById(id)).thenReturn(Optional.of(job));

        SnapshotJobDto result = snapshotJobService.getJob(id);

        assertThat(result.id()).isEqualTo(id);
        assertThat(result.status()).isEqualTo("ACTIVE");
    }

    @Test
    void getJob_throwsWhenNotFound() {
        UUID id = UUID.randomUUID();
        when(snapshotJobRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> snapshotJobService.getJob(id))
                .isInstanceOf(SnapshotJobNotFoundException.class);
    }

    @Test
    void claimSchedulableJobs_transitionsOnlyUpdatedRows() {
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        SnapshotJob firstPending = new SnapshotJob(
                firstId, "https://one.example", JobStatus.PENDING, "PT1H", Instant.now(), true
        );
        SnapshotJob firstInProgress = new SnapshotJob(
                firstId, "https://one.example", JobStatus.IN_PROGRESS, "PT1H", Instant.now(), true
        );
        SnapshotJob secondPending = new SnapshotJob(
                secondId, "https://two.example", JobStatus.PENDING, "PT1H", Instant.now(), true
        );

        when(snapshotJobRepository.findSchedulableJobIdsForUpdate(10)).thenReturn(List.of(firstId, secondId));
        when(snapshotJobRepository.findById(firstId)).thenReturn(Optional.of(firstPending), Optional.of(firstInProgress));
        when(snapshotJobRepository.findById(secondId)).thenReturn(Optional.of(secondPending));
        when(snapshotJobRepository.updateStatusIfMatches(firstId, JobStatus.PENDING.name(), JobStatus.IN_PROGRESS.name())).thenReturn(1);
        when(snapshotJobRepository.updateStatusIfMatches(secondId, JobStatus.PENDING.name(), JobStatus.IN_PROGRESS.name())).thenReturn(0);

        List<SnapshotJobDto> claimed = snapshotJobService.claimSchedulableJobs(10);

        assertThat(claimed).hasSize(1);
        assertThat(claimed.getFirst().status()).isEqualTo("IN_PROGRESS");
    }

    @Test
    void completeJob_storesVersionAndMarksActive() {
        UUID id = UUID.randomUUID();
        SnapshotJob job = new SnapshotJob(
                id, "https://example.com", JobStatus.IN_PROGRESS, "PT1H", Instant.now(), true
        );
        Instant capturedAt = Instant.parse("2026-07-12T10:00:00Z");

        when(snapshotJobRepository.findById(id)).thenReturn(Optional.of(job));
        when(snapshotJobRepository.save(job)).thenReturn(job);
        when(snapshotService.findLatestVersion(id)).thenReturn(Optional.empty());

        SnapshotJobDto result = snapshotJobService.completeJob(
                id,
                new CompleteSnapshotJobRequest("<html>done</html>", capturedAt)
        );

        verify(snapshotService).storeVersion(eq(id), eq("https://example.com"), eq("<html>done</html>"), eq(capturedAt));
        assertThat(result.status()).isEqualTo("ACTIVE");
        assertThat(result.lastSuccessfulScanAt()).isEqualTo(capturedAt);
        assertThat(result.nextScanAt()).isEqualTo(capturedAt.plus(Duration.ofHours(1)));
        assertThat(job.getStatus()).isEqualTo(JobStatus.ACTIVE);
    }

    @Test
    void completeJob_skipsVersionWhenHashUnchanged() {
        UUID id = UUID.randomUUID();
        SnapshotJob job = new SnapshotJob(
                id, "https://example.com", JobStatus.IN_PROGRESS, "PT1H", Instant.now(), true
        );
        Instant capturedAt = Instant.parse("2026-07-12T10:00:00Z");
        Snapshot latest = new Snapshot(
                UUID.randomUUID(),
                id,
                "https://example.com",
                "<html>same</html>",
                com.github.viktor6374.websnapshot.snapshot.domain.ContentHash.sha256("<html>same</html>"),
                capturedAt.minusSeconds(60)
        );

        when(snapshotJobRepository.findById(id)).thenReturn(Optional.of(job));
        when(snapshotJobRepository.save(job)).thenReturn(job);
        when(snapshotService.findLatestVersion(id)).thenReturn(Optional.of(latest));

        snapshotJobService.completeJob(
                id,
                new CompleteSnapshotJobRequest("<html>same</html>", capturedAt)
        );

        verify(snapshotService, never()).storeVersion(any(), any(), any(), any());
    }

    @Test
    void failJob_marksJobAsFailedAndSchedulesRetry() {
        UUID id = UUID.randomUUID();
        SnapshotJob job = new SnapshotJob(
                id, "https://example.com", JobStatus.IN_PROGRESS, "PT1H", Instant.now(), true
        );

        when(snapshotJobRepository.findById(id)).thenReturn(Optional.of(job));
        when(snapshotJobRepository.save(job)).thenReturn(job);

        SnapshotJobDto result = snapshotJobService.failJob(id, "network error");

        assertThat(result.status()).isEqualTo("FAILED");
        assertThat(result.errorMessage()).isEqualTo("network error");
        assertThat(result.nextScanAt()).isNotNull();
    }

    @Test
    void completeJob_isIdempotentWhenAlreadyActive() {
        UUID id = UUID.randomUUID();
        SnapshotJob job = new SnapshotJob(
                id, "https://example.com", JobStatus.ACTIVE, "PT1H", Instant.now(), true
        );

        when(snapshotJobRepository.findById(id)).thenReturn(Optional.of(job));

        SnapshotJobDto result = snapshotJobService.completeJob(
                id,
                new CompleteSnapshotJobRequest("<html>done</html>", Instant.now())
        );

        assertThat(result.status()).isEqualTo("ACTIVE");
        verify(snapshotService, never()).storeVersion(any(), any(), any(), any());
        verify(snapshotJobRepository, never()).save(any());
    }

    @Test
    void completeJob_throwsWhenStatusIsNotInProgress() {
        UUID id = UUID.randomUUID();
        SnapshotJob job = new SnapshotJob(
                id, "https://example.com", JobStatus.PENDING, "PT1H", Instant.now(), true
        );

        when(snapshotJobRepository.findById(id)).thenReturn(Optional.of(job));

        assertThatThrownBy(() -> snapshotJobService.completeJob(
                id,
                new CompleteSnapshotJobRequest("<html>done</html>", Instant.now())
        )).isInstanceOf(InvalidJobStateException.class);
    }

    @Test
    void failJob_isIdempotentWhenAlreadyFailed() {
        UUID id = UUID.randomUUID();
        SnapshotJob job = new SnapshotJob(
                id, "https://example.com", JobStatus.FAILED, "PT1H", Instant.now(), true
        );
        job.markFailed("previous error", Instant.now());

        when(snapshotJobRepository.findById(id)).thenReturn(Optional.of(job));

        SnapshotJobDto result = snapshotJobService.failJob(id, "new error");

        assertThat(result.status()).isEqualTo("FAILED");
        verify(snapshotJobRepository, never()).save(any());
    }

    @Test
    void recoverStalledInProgressJobs_failsTimedOutJobs() {
        UUID id = UUID.randomUUID();
        SnapshotJob job = new SnapshotJob(
                id, "https://example.com", JobStatus.IN_PROGRESS, "PT1H", Instant.now(), true
        );

        when(snapshotJobRepository.findStalledInProgressJobIdsForUpdate(any(Timestamp.class), eq(10)))
                .thenReturn(List.of(id));
        when(snapshotJobRepository.findById(id)).thenReturn(Optional.of(job));
        when(snapshotJobRepository.save(job)).thenReturn(job);

        int recovered = snapshotJobService.recoverStalledInProgressJobs(10, Duration.ofMinutes(30));

        assertThat(recovered).isEqualTo(1);
        assertThat(job.getStatus()).isEqualTo(JobStatus.FAILED);
        assertThat(job.getErrorMessage()).contains("Processing timed out");
    }

    @Test
    void pauseJob_disablesScheduling() {
        UUID id = UUID.randomUUID();
        SnapshotJob job = new SnapshotJob(
                id, "https://example.com", JobStatus.ACTIVE, "PT1H", Instant.now(), true
        );

        when(snapshotJobRepository.findById(id)).thenReturn(Optional.of(job));
        when(snapshotJobRepository.save(job)).thenReturn(job);

        SnapshotJobDto result = snapshotJobService.pauseJob(id);

        assertThat(result.active()).isFalse();
        assertThat(job.isActive()).isFalse();
    }

    @Test
    void resumeJob_enablesScheduling() {
        UUID id = UUID.randomUUID();
        SnapshotJob job = new SnapshotJob(
                id, "https://example.com", JobStatus.ACTIVE, "PT1H", Instant.now().minusSeconds(3600), false
        );

        when(snapshotJobRepository.findById(id)).thenReturn(Optional.of(job));
        when(snapshotJobRepository.save(job)).thenReturn(job);

        SnapshotJobDto result = snapshotJobService.resumeJob(id);

        assertThat(result.active()).isTrue();
        assertThat(job.isActive()).isTrue();
    }
}
