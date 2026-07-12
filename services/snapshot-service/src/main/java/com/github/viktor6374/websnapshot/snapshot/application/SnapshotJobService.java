package com.github.viktor6374.websnapshot.snapshot.application;

import com.github.viktor6374.websnapshot.messaging.api.dto.CompleteSnapshotJobRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.CreateSnapshotJobRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.SnapshotJobDto;
import com.github.viktor6374.websnapshot.messaging.api.dto.SnapshotVersionDto;
import com.github.viktor6374.websnapshot.snapshot.domain.ContentHash;
import com.github.viktor6374.websnapshot.snapshot.domain.JobStatus;
import com.github.viktor6374.websnapshot.snapshot.domain.Snapshot;
import com.github.viktor6374.websnapshot.snapshot.domain.SnapshotJob;
import com.github.viktor6374.websnapshot.snapshot.infrastructure.metrics.SnapshotMetrics;
import com.github.viktor6374.websnapshot.snapshot.infrastructure.persistence.SnapshotJobRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class SnapshotJobService {

    private static final Logger log = LoggerFactory.getLogger(SnapshotJobService.class);

    private final SnapshotJobRepository snapshotJobRepository;
    private final SnapshotService snapshotService;
    private final SnapshotMetrics snapshotMetrics;
    private final Duration defaultScanInterval;

    public SnapshotJobService(SnapshotJobRepository snapshotJobRepository,
                              SnapshotService snapshotService,
                              SnapshotMetrics snapshotMetrics,
                              @Value("${app.monitoring.default-scan-interval:PT1H}") Duration defaultScanInterval) {
        this.snapshotJobRepository = snapshotJobRepository;
        this.snapshotService = snapshotService;
        this.snapshotMetrics = snapshotMetrics;
        this.defaultScanInterval = defaultScanInterval;
    }

    @Transactional
    public SnapshotJobDto createJob(CreateSnapshotJobRequest request) {
        Duration scanInterval = resolveScanInterval(request.scanInterval());
        Instant now = Instant.now();
        SnapshotJob job = new SnapshotJob(
                UUID.randomUUID(),
                request.url(),
                JobStatus.PENDING,
                scanInterval.toString(),
                now,
                true
        );
        SnapshotJob saved = snapshotJobRepository.save(job);
        snapshotMetrics.recordCreated();
        log.info("Snapshot job {} created with status PENDING, scanInterval={}, nextScanAt={}",
                saved.getId(), saved.getScanInterval(), saved.getNextScanAt());
        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public SnapshotJobDto getJob(UUID id) {
        SnapshotJob job = snapshotJobRepository.findById(id)
                .orElseThrow(() -> new SnapshotJobNotFoundException(id));
        return toDto(job);
    }

    @Transactional
    public List<SnapshotJobDto> claimSchedulableJobs(int limit) {
        List<UUID> schedulableIds = snapshotJobRepository.findSchedulableJobIdsForUpdate(limit);
        List<SnapshotJobDto> claimed = new ArrayList<>();

        for (UUID id : schedulableIds) {
            SnapshotJob job = snapshotJobRepository.findById(id)
                    .orElseThrow(() -> new SnapshotJobNotFoundException(id));
            int updated = snapshotJobRepository.updateStatusIfMatches(
                    id,
                    job.getStatus().name(),
                    JobStatus.IN_PROGRESS.name()
            );
            if (updated == 1) {
                SnapshotJob claimedJob = snapshotJobRepository.findById(id)
                        .orElseThrow(() -> new SnapshotJobNotFoundException(id));
                log.info("Snapshot job {} {} -> IN_PROGRESS (nextScanAt={})",
                        id, job.getStatus(), claimedJob.getNextScanAt());
                claimed.add(toDto(claimedJob));
            }
        }

        return claimed;
    }

    @Transactional
    public int recoverStalledInProgressJobs(int limit, Duration timeout) {
        Instant cutoff = Instant.now().minus(timeout);
        List<UUID> stalledIds = snapshotJobRepository.findStalledInProgressJobIdsForUpdate(
                Timestamp.from(cutoff),
                limit
        );
        int recovered = 0;
        for (UUID id : stalledIds) {
            failJob(id, "Processing timed out after " + timeout);
            recovered++;
        }
        if (recovered > 0) {
            log.warn("Recovered {} stalled IN_PROGRESS snapshot job(s)", recovered);
        }
        return recovered;
    }

    @Transactional
    public SnapshotJobDto completeJob(UUID id, CompleteSnapshotJobRequest request) {
        SnapshotJob job = snapshotJobRepository.findById(id)
                .orElseThrow(() -> new SnapshotJobNotFoundException(id));

        if (job.getStatus() == JobStatus.ACTIVE) {
            log.info("Snapshot job {} already ACTIVE, ignoring duplicate completion", id);
            return toDto(job);
        }
        if (job.getStatus() != JobStatus.IN_PROGRESS) {
            throw new InvalidJobStateException(id, job.getStatus(), JobStatus.IN_PROGRESS);
        }
        String contentHash = ContentHash.sha256(request.content());
        boolean contentChanged = snapshotService.findLatestVersion(id)
                .map(Snapshot::getContentHash)
                .map(hash -> !hash.equals(contentHash))
                .orElse(true);

        if (contentChanged) {
            snapshotService.storeVersion(id, job.getUrl(), request.content(), request.capturedAt());
            log.info("Snapshot job {} stored new version with hash={}", id, contentHash);
        } else {
            log.info("Snapshot job {} content unchanged (hash={}), skipping new version", id, contentHash);
        }

        Duration interval = Duration.parse(job.getScanInterval());
        Instant nextScanAt = request.capturedAt().plus(interval);
        job.markActive(request.capturedAt(), nextScanAt);
        SnapshotJob saved = snapshotJobRepository.save(job);
        snapshotMetrics.recordCompleted();
        log.info("Snapshot job {} IN_PROGRESS -> ACTIVE, nextScanAt={}", id, nextScanAt);
        return toDto(saved);
    }

    @Transactional
    public SnapshotJobDto failJob(UUID id, String errorMessage) {
        SnapshotJob job = snapshotJobRepository.findById(id)
                .orElseThrow(() -> new SnapshotJobNotFoundException(id));

        if (job.getStatus() == JobStatus.FAILED) {
            log.info("Snapshot job {} already FAILED, ignoring duplicate failure report", id);
            return toDto(job);
        }
        if (job.getStatus() != JobStatus.IN_PROGRESS) {
            throw new InvalidJobStateException(id, job.getStatus(), JobStatus.IN_PROGRESS);
        }
        Instant nextScanAt = job.isActive()
                ? Instant.now().plus(Duration.parse(job.getScanInterval()))
                : job.getNextScanAt();
        job.markFailed(errorMessage, nextScanAt);
        SnapshotJob saved = snapshotJobRepository.save(job);
        snapshotMetrics.recordFailed();
        log.warn("Snapshot job {} -> FAILED, nextScanAt={}: {}", id, nextScanAt, errorMessage);
        return toDto(saved);
    }

    @Transactional
    public SnapshotJobDto pauseJob(UUID id) {
        SnapshotJob job = snapshotJobRepository.findById(id)
                .orElseThrow(() -> new SnapshotJobNotFoundException(id));
        job.pause();
        SnapshotJob saved = snapshotJobRepository.save(job);
        log.info("Snapshot job {} paused", id);
        return toDto(saved);
    }

    @Transactional
    public SnapshotJobDto resumeJob(UUID id) {
        SnapshotJob job = snapshotJobRepository.findById(id)
                .orElseThrow(() -> new SnapshotJobNotFoundException(id));
        Instant nextScanAt = job.getNextScanAt();
        if (nextScanAt == null || !nextScanAt.isAfter(Instant.now())) {
            nextScanAt = Instant.now();
        }
        job.resume(nextScanAt);
        SnapshotJob saved = snapshotJobRepository.save(job);
        log.info("Snapshot job {} resumed, nextScanAt={}", id, nextScanAt);
        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public List<SnapshotVersionDto> getVersions(UUID jobId) {
        snapshotJobRepository.findById(jobId)
                .orElseThrow(() -> new SnapshotJobNotFoundException(jobId));
        return snapshotService.getVersions(jobId);
    }

    private Duration resolveScanInterval(String scanInterval) {
        if (scanInterval == null || scanInterval.isBlank()) {
            return defaultScanInterval;
        }
        return Duration.parse(scanInterval);
    }

    private SnapshotJobDto toDto(SnapshotJob job) {
        return new SnapshotJobDto(
                job.getId(),
                job.getUrl(),
                job.getStatus().name(),
                job.getCreatedAt(),
                job.getUpdatedAt(),
                job.getFinishedAt(),
                job.getErrorMessage(),
                job.getScanInterval(),
                job.getNextScanAt(),
                job.getLastSuccessfulScanAt(),
                job.isActive()
        );
    }
}
