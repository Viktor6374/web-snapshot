package com.github.viktor6374.websnapshot.messaging.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CaptureRequest(
        @NotBlank(message = "URL must not be blank")
        @Pattern(
                regexp = "^https?://\\S+$",
                message = "URL must start with http:// or https://"
        )
        String url
) {
}
