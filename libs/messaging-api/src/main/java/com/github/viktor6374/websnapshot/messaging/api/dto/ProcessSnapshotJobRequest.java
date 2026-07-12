package com.github.viktor6374.websnapshot.messaging.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record ProcessSnapshotJobRequest(
        @NotNull(message = "Job id must not be null")
        UUID id,
        @NotBlank(message = "URL must not be blank")
        String url
) {
}
