package com.github.viktor6374.websnapshot.messaging.api.dto;

import jakarta.validation.constraints.NotBlank;

public record FailSnapshotJobRequest(
        @NotBlank(message = "Error message must not be blank")
        String errorMessage
) {
}
