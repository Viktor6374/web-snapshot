package com.github.viktor6374.websnapshot.gateway.infrastructure.client;

import com.github.viktor6374.websnapshot.messaging.api.dto.DiffResult;
import com.github.viktor6374.websnapshot.messaging.api.port.DiffPort;
import com.github.viktor6374.websnapshot.resilience.ResilienceCallExecutor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Component
public class DiffRestClient implements DiffPort {

    private static final String INSTANCE_NAME = "diff-service";

    private final RestClient restClient;
    private final String baseUrl;
    private final ResilienceCallExecutor resilienceCallExecutor;

    public DiffRestClient(RestClient.Builder restClientBuilder,
                          @Value("${app.services.diff-url}") String diffUrl,
                          ResilienceCallExecutor resilienceCallExecutor) {
        this.baseUrl = diffUrl;
        this.restClient = restClientBuilder.baseUrl(diffUrl).build();
        this.resilienceCallExecutor = resilienceCallExecutor;
    }

    @Override
    public DiffResult compare(UUID leftVersionId, UUID rightVersionId) {
        return resilienceCallExecutor.executeRemote(
                INSTANCE_NAME,
                baseUrl + "/api/v1/diff",
                () -> restClient.get()
                        .uri(uriBuilder -> uriBuilder
                                .path("/api/v1/diff")
                                .queryParam("leftVersionId", leftVersionId)
                                .queryParam("rightVersionId", rightVersionId)
                                .build())
                        .retrieve()
                        .body(DiffResult.class)
        );
    }
}
