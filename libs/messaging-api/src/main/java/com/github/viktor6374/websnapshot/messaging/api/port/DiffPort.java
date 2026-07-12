package com.github.viktor6374.websnapshot.messaging.api.port;

import com.github.viktor6374.websnapshot.messaging.api.dto.DiffResult;

import java.util.UUID;

public interface DiffPort {

    DiffResult compare(UUID leftVersionId, UUID rightVersionId);
}
