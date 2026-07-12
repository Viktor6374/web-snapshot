package com.github.viktor6374.websnapshot.messaging.api.dto;

import java.time.Instant;
import java.util.UUID;

public record SnapshotVersionDto(
        UUID id,
        UUID jobId,
        Instant capturedAt,
        String contentHash
) {
}
