package com.github.viktor6374.websnapshot.fetcher.infrastructure.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.viktor6374.websnapshot.messaging.api.dto.CompleteSnapshotJobRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.ProcessSnapshotJobRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.SnapshotJobDto;
import com.github.viktor6374.websnapshot.messaging.api.port.SnapshotPort;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "app.executor.core-pool-size=1",
        "app.executor.max-pool-size=1",
        "app.executor.queue-capacity=10"
})
class SnapshotJobProcessingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private SnapshotPort snapshotPort;

    private HttpServer pageServer;
    private int pagePort;

    @BeforeEach
    void setUp() throws IOException {
        pageServer = HttpServer.create(new InetSocketAddress(0), 0);
        pagePort = pageServer.getAddress().getPort();
        pageServer.createContext("/page", exchange -> {
            byte[] body = "<html>integration</html>".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        pageServer.start();
    }

    @AfterEach
    void tearDown() {
        if (pageServer != null) {
            pageServer.stop(0);
        }
    }

    @Test
    void processesJobSuccessfully() throws Exception {
        UUID jobId = UUID.randomUUID();
        String pageUrl = "http://localhost:" + pagePort + "/page";
        SnapshotJobDto completedJob = new SnapshotJobDto(
                jobId,
                pageUrl,
                "ACTIVE",
                Instant.now(),
                Instant.now(),
                null,
                null,
                "PT1H",
                Instant.now().plusSeconds(3600),
                Instant.now(),
                true
        );

        doAnswer(invocation -> completedJob)
                .when(snapshotPort)
                .completeSnapshotJob(eq(jobId), any(CompleteSnapshotJobRequest.class));

        ProcessSnapshotJobRequest request = new ProcessSnapshotJobRequest(jobId, pageUrl);

        mockMvc.perform(post("/api/v1/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isAccepted());

        verify(snapshotPort, org.mockito.Mockito.timeout(5000).times(1))
                .completeSnapshotJob(eq(jobId), any(CompleteSnapshotJobRequest.class));
    }
}
