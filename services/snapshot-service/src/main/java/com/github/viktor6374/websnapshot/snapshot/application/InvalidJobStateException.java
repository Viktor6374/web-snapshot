package com.github.viktor6374.websnapshot.snapshot.application;

import com.github.viktor6374.websnapshot.snapshot.domain.JobStatus;

import java.util.UUID;

public class InvalidJobStateException extends RuntimeException {

    public InvalidJobStateException(UUID jobId, JobStatus actual, JobStatus expected) {
        super("Snapshot job " + jobId + " is in state " + actual + ", expected " + expected);
    }
}
