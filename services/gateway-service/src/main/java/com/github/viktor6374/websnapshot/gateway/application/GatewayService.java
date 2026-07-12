package com.github.viktor6374.websnapshot.gateway.application;

import com.github.viktor6374.websnapshot.messaging.api.dto.CaptureRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.CaptureResponse;
import com.github.viktor6374.websnapshot.messaging.api.dto.CreateSnapshotJobRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.DiffResult;
import com.github.viktor6374.websnapshot.messaging.api.dto.SnapshotJobDto;
import com.github.viktor6374.websnapshot.messaging.api.dto.SnapshotVersionDto;
import com.github.viktor6374.websnapshot.messaging.api.port.DiffPort;
import com.github.viktor6374.websnapshot.messaging.api.port.FetcherPort;
import com.github.viktor6374.websnapshot.messaging.api.port.SnapshotPort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class GatewayService {

    private final FetcherPort fetcherPort;
    private final SnapshotPort snapshotPort;
    private final DiffPort diffPort;

    public GatewayService(FetcherPort fetcherPort, SnapshotPort snapshotPort, DiffPort diffPort) {
        this.fetcherPort = fetcherPort;
        this.snapshotPort = snapshotPort;
        this.diffPort = diffPort;
    }

    public CaptureResponse capture(CaptureRequest request) {
        return fetcherPort.capture(request);
    }

    public SnapshotJobDto createSnapshotJob(CreateSnapshotJobRequest request) {
        return snapshotPort.createSnapshotJob(request);
    }

    public SnapshotJobDto getSnapshotJob(UUID id) {
        return snapshotPort.getSnapshotJob(id);
    }

    public SnapshotJobDto pauseSnapshotJob(UUID id) {
        return snapshotPort.pauseSnapshotJob(id);
    }

    public SnapshotJobDto resumeSnapshotJob(UUID id) {
        return snapshotPort.resumeSnapshotJob(id);
    }

    public List<SnapshotVersionDto> getSnapshotVersions(UUID id) {
        return snapshotPort.getSnapshotVersions(id);
    }

    public DiffResult compare(UUID leftVersionId, UUID rightVersionId) {
        return diffPort.compare(leftVersionId, rightVersionId);
    }
}
