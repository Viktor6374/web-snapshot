package com.github.viktor6374.websnapshot.fetcher.application;

import java.util.UUID;

public class JobQueueFullException extends RuntimeException {

    public JobQueueFullException(UUID jobId) {
        super("Fetcher queue is full, cannot accept snapshot job " + jobId);
    }
}
