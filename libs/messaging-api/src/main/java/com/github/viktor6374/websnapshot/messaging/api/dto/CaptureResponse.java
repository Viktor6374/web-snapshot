package com.github.viktor6374.websnapshot.messaging.api.dto;

import java.util.UUID;

public record CaptureResponse(UUID jobId, String status) {
}
