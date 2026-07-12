package com.github.viktor6374.websnapshot.messaging.api.dto;

public record DiffChangeDto(
        String type,
        String oldText,
        String newText
) {
}
