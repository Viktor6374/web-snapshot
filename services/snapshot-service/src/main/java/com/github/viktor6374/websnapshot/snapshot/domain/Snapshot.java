package com.github.viktor6374.websnapshot.snapshot.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "snapshots")
public class Snapshot {

    @Id
    private UUID id;

    @Column
    private UUID jobId;

    @Column(nullable = false)
    private String url;

    @Lob
    @Column(nullable = false)
    private String content;

    @Column(nullable = false, length = 64)
    private String contentHash;

    @Column(nullable = false)
    private Instant capturedAt;

    protected Snapshot() {
    }

    public Snapshot(UUID id, UUID jobId, String url, String content, String contentHash, Instant capturedAt) {
        this.id = id;
        this.jobId = jobId;
        this.url = url;
        this.content = content;
        this.contentHash = contentHash;
        this.capturedAt = capturedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getJobId() {
        return jobId;
    }

    public String getUrl() {
        return url;
    }

    public String getContent() {
        return content;
    }

    public String getContentHash() {
        return contentHash;
    }

    public Instant getCapturedAt() {
        return capturedAt;
    }
}
