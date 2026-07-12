package com.github.viktor6374.websnapshot.snapshot.infrastructure.client;

import com.github.viktor6374.websnapshot.messaging.api.dto.CaptureRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.CaptureResponse;
import com.github.viktor6374.websnapshot.messaging.api.dto.ProcessSnapshotJobRequest;
import com.github.viktor6374.websnapshot.messaging.api.port.FetcherPort;
import com.github.viktor6374.websnapshot.resilience.ResilienceCallExecutor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class FetcherRestClient implements FetcherPort {

    private static final String INSTANCE_NAME = "fetcher-service";

    private final RestClient restClient;
    private final String baseUrl;
    private final ResilienceCallExecutor resilienceCallExecutor;

    public FetcherRestClient(RestClient.Builder restClientBuilder,
                             @Value("${app.services.fetcher-url}") String fetcherUrl,
                             ResilienceCallExecutor resilienceCallExecutor) {
        this.baseUrl = fetcherUrl;
        this.restClient = restClientBuilder.baseUrl(fetcherUrl).build();
        this.resilienceCallExecutor = resilienceCallExecutor;
    }

    @Override
    public CaptureResponse capture(CaptureRequest request) {
        return resilienceCallExecutor.executeRemote(
                INSTANCE_NAME,
                baseUrl + "/api/v1/captures",
                () -> restClient.post()
                        .uri("/api/v1/captures")
                        .body(request)
                        .retrieve()
                        .body(CaptureResponse.class)
        );
    }

    @Override
    public void submitSnapshotJob(ProcessSnapshotJobRequest request) {
        resilienceCallExecutor.executeRemoteVoid(
                INSTANCE_NAME,
                baseUrl + "/api/v1/jobs",
                () -> restClient.post()
                        .uri("/api/v1/jobs")
                        .body(request)
                        .retrieve()
                        .toBodilessEntity()
        );
    }
}
