package com.github.viktor6374.websnapshot.snapshot.infrastructure.metrics;

import com.github.viktor6374.websnapshot.snapshot.domain.JobStatus;
import com.github.viktor6374.websnapshot.snapshot.infrastructure.persistence.SnapshotJobRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class SnapshotMetrics {

    private final Counter jobsCreated;
    private final Counter jobsCompleted;
    private final Counter jobsFailed;

    public SnapshotMetrics(MeterRegistry meterRegistry, SnapshotJobRepository snapshotJobRepository) {
        this.jobsCreated = Counter.builder("snapshot.jobs.created")
                .description("Created snapshot jobs")
                .register(meterRegistry);
        this.jobsCompleted = Counter.builder("snapshot.jobs.completed")
                .description("Successfully completed snapshot scans")
                .register(meterRegistry);
        this.jobsFailed = Counter.builder("snapshot.jobs.failed")
                .description("Failed snapshot jobs")
                .register(meterRegistry);
        Gauge.builder("snapshot.jobs.active", snapshotJobRepository,
                        repository -> repository.countByStatus(JobStatus.IN_PROGRESS))
                .description("Snapshot jobs currently in progress")
                .register(meterRegistry);
    }

    public void recordCreated() {
        jobsCreated.increment();
    }

    public void recordCompleted() {
        jobsCompleted.increment();
    }

    public void recordFailed() {
        jobsFailed.increment();
    }
}
