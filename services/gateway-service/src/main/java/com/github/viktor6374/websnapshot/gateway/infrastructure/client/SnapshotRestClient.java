package com.github.viktor6374.websnapshot.gateway.infrastructure.client;

import com.github.viktor6374.websnapshot.messaging.api.dto.CompleteSnapshotJobRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.CreateSnapshotJobRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.FailSnapshotJobRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.SnapshotDto;
import com.github.viktor6374.websnapshot.messaging.api.dto.SnapshotJobDto;
import com.github.viktor6374.websnapshot.messaging.api.dto.SnapshotVersionDto;
import com.github.viktor6374.websnapshot.messaging.api.port.SnapshotPort;
import com.github.viktor6374.websnapshot.resilience.ResilienceCallExecutor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.UUID;

@Component
public class SnapshotRestClient implements SnapshotPort {

    private static final String INSTANCE_NAME = "snapshot-service";

    private final RestClient restClient;
    private final String baseUrl;
    private final ResilienceCallExecutor resilienceCallExecutor;

    public SnapshotRestClient(RestClient.Builder restClientBuilder,
                              @Value("${app.services.snapshot-url}") String snapshotUrl,
                              ResilienceCallExecutor resilienceCallExecutor) {
        this.baseUrl = snapshotUrl;
        this.restClient = restClientBuilder.baseUrl(snapshotUrl).build();
        this.resilienceCallExecutor = resilienceCallExecutor;
    }

    @Override
    public SnapshotJobDto createSnapshotJob(CreateSnapshotJobRequest request) {
        return execute("/api/v1/snapshots", () -> restClient.post()
                .uri("/api/v1/snapshots")
                .body(request)
                .retrieve()
                .body(SnapshotJobDto.class));
    }

    @Override
    public SnapshotJobDto getSnapshotJob(UUID id) {
        return execute("/api/v1/snapshots/{id}", () -> restClient.get()
                .uri("/api/v1/snapshots/{id}", id)
                .retrieve()
                .body(SnapshotJobDto.class));
    }

    @Override
    public SnapshotJobDto completeSnapshotJob(UUID id, CompleteSnapshotJobRequest request) {
        return execute("/api/v1/snapshots/{id}/complete", () -> restClient.post()
                .uri("/api/v1/snapshots/{id}/complete", id)
                .body(request)
                .retrieve()
                .body(SnapshotJobDto.class));
    }

    @Override
    public SnapshotJobDto failSnapshotJob(UUID id, FailSnapshotJobRequest request) {
        return execute("/api/v1/snapshots/{id}/fail", () -> restClient.post()
                .uri("/api/v1/snapshots/{id}/fail", id)
                .body(request)
                .retrieve()
                .body(SnapshotJobDto.class));
    }

    @Override
    public SnapshotJobDto pauseSnapshotJob(UUID id) {
        return execute("/api/v1/snapshots/{id}/pause", () -> restClient.post()
                .uri("/api/v1/snapshots/{id}/pause", id)
                .retrieve()
                .body(SnapshotJobDto.class));
    }

    @Override
    public SnapshotJobDto resumeSnapshotJob(UUID id) {
        return execute("/api/v1/snapshots/{id}/resume", () -> restClient.post()
                .uri("/api/v1/snapshots/{id}/resume", id)
                .retrieve()
                .body(SnapshotJobDto.class));
    }

    @Override
    public List<SnapshotVersionDto> getSnapshotVersions(UUID jobId) {
        return execute("/api/v1/snapshots/{id}/versions", () -> restClient.get()
                .uri("/api/v1/snapshots/{id}/versions", jobId)
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                }));
    }

    @Override
    public SnapshotDto getSnapshot(UUID id) {
        return execute("/api/v1/snapshot-contents/{id}", () -> restClient.get()
                .uri("/api/v1/snapshot-contents/{id}", id)
                .retrieve()
                .body(SnapshotDto.class));
    }

    @Override
    public SnapshotDto storeSnapshot(SnapshotDto snapshot) {
        return execute("/api/v1/snapshot-contents", () -> restClient.post()
                .uri("/api/v1/snapshot-contents")
                .body(snapshot)
                .retrieve()
                .body(SnapshotDto.class));
    }

    private <T> T execute(String path, java.util.function.Supplier<T> supplier) {
        return resilienceCallExecutor.executeRemote(INSTANCE_NAME, baseUrl + path, supplier);
    }
}
