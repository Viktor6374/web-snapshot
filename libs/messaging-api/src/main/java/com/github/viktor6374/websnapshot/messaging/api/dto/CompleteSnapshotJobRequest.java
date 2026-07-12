package com.github.viktor6374.websnapshot.messaging.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record CompleteSnapshotJobRequest(
        @NotBlank(message = "Content must not be blank")
        String content,
        @NotNull(message = "CapturedAt must not be null")
        Instant capturedAt
) {
}
