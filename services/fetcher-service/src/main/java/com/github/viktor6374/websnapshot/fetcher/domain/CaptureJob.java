package com.github.viktor6374.websnapshot.fetcher.domain;

import java.util.UUID;

public class CaptureJob {

    private final UUID jobId;
    private final String url;
    private final String status;

    public CaptureJob(UUID jobId, String url, String status) {
        this.jobId = jobId;
        this.url = url;
        this.status = status;
    }

    public UUID getJobId() {
        return jobId;
    }

    public String getUrl() {
        return url;
    }

    public String getStatus() {
        return status;
    }
}
