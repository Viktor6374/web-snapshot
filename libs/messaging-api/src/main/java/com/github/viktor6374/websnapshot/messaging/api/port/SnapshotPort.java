package com.github.viktor6374.websnapshot.messaging.api.port;

import com.github.viktor6374.websnapshot.messaging.api.dto.CompleteSnapshotJobRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.CreateSnapshotJobRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.FailSnapshotJobRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.SnapshotDto;
import com.github.viktor6374.websnapshot.messaging.api.dto.SnapshotJobDto;
import com.github.viktor6374.websnapshot.messaging.api.dto.SnapshotVersionDto;

import java.util.List;
import java.util.UUID;

public interface SnapshotPort {

    SnapshotJobDto createSnapshotJob(CreateSnapshotJobRequest request);

    SnapshotJobDto getSnapshotJob(UUID id);

    SnapshotJobDto completeSnapshotJob(UUID id, CompleteSnapshotJobRequest request);

    SnapshotJobDto failSnapshotJob(UUID id, FailSnapshotJobRequest request);

    SnapshotJobDto pauseSnapshotJob(UUID id);

    SnapshotJobDto resumeSnapshotJob(UUID id);

    List<SnapshotVersionDto> getSnapshotVersions(UUID jobId);

    SnapshotDto getSnapshot(UUID id);

    SnapshotDto storeSnapshot(SnapshotDto snapshot);
}
