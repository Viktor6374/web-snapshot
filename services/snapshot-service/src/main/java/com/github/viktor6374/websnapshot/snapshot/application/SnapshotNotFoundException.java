package com.github.viktor6374.websnapshot.snapshot.application;

import java.util.UUID;

public class SnapshotNotFoundException extends RuntimeException {

    public SnapshotNotFoundException(UUID id) {
        super("Snapshot not found: " + id);
    }
}
