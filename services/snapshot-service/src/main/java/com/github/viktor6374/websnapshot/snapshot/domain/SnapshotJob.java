package com.github.viktor6374.websnapshot.snapshot.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "snapshot_jobs")
public class SnapshotJob {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String url;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private JobStatus status;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @Column
    private Instant finishedAt;

    @Column(length = 2048)
    private String errorMessage;

    @Column(nullable = false, length = 32)
    private String scanInterval;

    @Column(nullable = false)
    private Instant nextScanAt;

    @Column
    private Instant lastSuccessfulScanAt;

    @Column(nullable = false)
    private boolean active;

    protected SnapshotJob() {
    }

    public SnapshotJob(UUID id, String url, JobStatus status, String scanInterval, Instant nextScanAt, boolean active) {
        this.id = id;
        this.url = url;
        this.status = status;
        this.scanInterval = scanInterval;
        this.nextScanAt = nextScanAt;
        this.active = active;
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            Instant now = Instant.now();
            createdAt = now;
            updatedAt = now;
        }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public void markActive(Instant lastScanAt, Instant nextScanAt) {
        this.status = JobStatus.ACTIVE;
        this.lastSuccessfulScanAt = lastScanAt;
        this.nextScanAt = nextScanAt;
        this.errorMessage = null;
        this.finishedAt = null;
        this.updatedAt = Instant.now();
    }

    public void markFailed(String message, Instant nextScanAt) {
        this.status = JobStatus.FAILED;
        this.errorMessage = message;
        this.nextScanAt = nextScanAt;
        this.updatedAt = Instant.now();
    }

    public void pause() {
        this.active = false;
        this.updatedAt = Instant.now();
    }

    public void resume(Instant nextScanAt) {
        this.active = true;
        this.nextScanAt = nextScanAt;
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getUrl() {
        return url;
    }

    public JobStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public String getScanInterval() {
        return scanInterval;
    }

    public Instant getNextScanAt() {
        return nextScanAt;
    }

    public Instant getLastSuccessfulScanAt() {
        return lastSuccessfulScanAt;
    }

    public boolean isActive() {
        return active;
    }
}
