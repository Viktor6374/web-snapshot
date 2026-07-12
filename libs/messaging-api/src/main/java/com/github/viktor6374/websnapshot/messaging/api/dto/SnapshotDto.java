package com.github.viktor6374.websnapshot.messaging.api.dto;

import java.time.Instant;
import java.util.UUID;

public record SnapshotDto(UUID id, String url, String content, Instant capturedAt) {
}
