package com.github.viktor6374.websnapshot.messaging.api.dto;

import java.util.List;
import java.util.UUID;

public record DiffResult(
        UUID leftVersionId,
        UUID rightVersionId,
        boolean hasChanges,
        int totalChanges,
        List<DiffChangeDto> changes
) {
}
