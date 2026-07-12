package com.github.viktor6374.websnapshot.snapshot.application;

import java.util.UUID;

public class SnapshotJobNotFoundException extends RuntimeException {

    public SnapshotJobNotFoundException(UUID id) {
        super("Snapshot job not found: " + id);
    }
}
