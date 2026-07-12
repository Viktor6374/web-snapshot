package com.github.viktor6374.websnapshot.messaging.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CreateSnapshotJobRequest(
        @NotBlank(message = "URL must not be blank")
        @Pattern(
                regexp = "^https?://\\S+$",
                message = "URL must start with http:// or https://"
        )
        String url,
        @Pattern(
                regexp = "^P(T\\d+[HMST])?|P\\d+D(T\\d+[HMST])?$",
                message = "scanInterval must be a valid ISO-8601 duration (e.g. PT5M, PT1H, P1D)"
        )
        String scanInterval
) {
}
