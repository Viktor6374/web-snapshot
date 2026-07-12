package com.github.viktor6374.websnapshot.snapshot.infrastructure.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.viktor6374.websnapshot.messaging.api.dto.CompleteSnapshotJobRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.CreateSnapshotJobRequest;
import com.github.viktor6374.websnapshot.snapshot.infrastructure.persistence.SnapshotJobRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:snapshot_integration_test;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.liquibase.change-log=classpath:db/changelog/db.changelog-master.yaml",
        "spring.task.scheduling.enabled=false",
        "app.monitoring.default-scan-interval=PT1H"
})
class SnapshotJobControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SnapshotJobRepository snapshotJobRepository;

    @Test
    void createSnapshotJob_returnsPendingJob() throws Exception {
        CreateSnapshotJobRequest request = new CreateSnapshotJobRequest("https://example.com", "PT5M");

        mockMvc.perform(post("/api/v1/snapshots")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.url", is("https://example.com")))
                .andExpect(jsonPath("$.status", is("PENDING")))
                .andExpect(jsonPath("$.scanInterval", is("PT5M")))
                .andExpect(jsonPath("$.active", is(true)))
                .andExpect(jsonPath("$.nextScanAt", notNullValue()));
    }

    @Test
    void createSnapshotJob_returnsBadRequestForInvalidUrl() throws Exception {
        mockMvc.perform(post("/api/v1/snapshots")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"invalid-url\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.message", notNullValue()));
    }

    @Test
    void getSnapshotJob_returnsExistingJob() throws Exception {
        CreateSnapshotJobRequest request = new CreateSnapshotJobRequest("https://example.org", null);

        String response = mockMvc.perform(post("/api/v1/snapshots")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        UUID jobId = UUID.fromString(objectMapper.readTree(response).get("id").asText());

        mockMvc.perform(get("/api/v1/snapshots/{id}", jobId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(jobId.toString())))
                .andExpect(jsonPath("$.url", is("https://example.org")))
                .andExpect(jsonPath("$.status", is("PENDING")))
                .andExpect(jsonPath("$.scanInterval", is("PT1H")));
    }

    @Test
    void getSnapshotJob_returnsNotFoundForMissingJob() throws Exception {
        UUID missingId = UUID.randomUUID();

        mockMvc.perform(get("/api/v1/snapshots/{id}", missingId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", is("Snapshot job not found: " + missingId)));
    }

    @Test
    @Transactional
    void monitoringFlow_completePauseResumeAndVersions() throws Exception {
        CreateSnapshotJobRequest request = new CreateSnapshotJobRequest("https://monitoring.example", "PT1H");

        String createResponse = mockMvc.perform(post("/api/v1/snapshots")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        UUID jobId = UUID.fromString(objectMapper.readTree(createResponse).get("id").asText());
        snapshotJobRepository.updateStatusIfMatches(jobId, "PENDING", "IN_PROGRESS");
        Instant capturedAt = Instant.parse("2026-07-12T12:00:00Z");

        mockMvc.perform(post("/api/v1/snapshots/{id}/complete", jobId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CompleteSnapshotJobRequest("<html>v1</html>", capturedAt)
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("ACTIVE")))
                .andExpect(jsonPath("$.lastSuccessfulScanAt", notNullValue()))
                .andExpect(jsonPath("$.nextScanAt", notNullValue()));

        mockMvc.perform(get("/api/v1/snapshots/{id}/versions", jobId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].jobId", is(jobId.toString())))
                .andExpect(jsonPath("$[0].contentHash", notNullValue()));

        mockMvc.perform(post("/api/v1/snapshots/{id}/complete", jobId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CompleteSnapshotJobRequest("<html>v1</html>", capturedAt.plusSeconds(60))
                        )))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/snapshots/{id}/versions", jobId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(post("/api/v1/snapshots/{id}/pause", jobId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active", is(false)));

        mockMvc.perform(post("/api/v1/snapshots/{id}/resume", jobId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active", is(true)));
    }
}
