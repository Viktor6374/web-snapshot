package com.github.viktor6374.websnapshot.messaging.api.dto;

import java.time.Instant;
import java.util.UUID;

public record SnapshotJobDto(
        UUID id,
        String url,
        String status,
        Instant createdAt,
        Instant updatedAt,
        Instant finishedAt,
        String errorMessage,
        String scanInterval,
        Instant nextScanAt,
        Instant lastSuccessfulScanAt,
        boolean active
) {
}
