package com.github.viktor6374.websnapshot.diff.infrastructure.web;

import com.github.viktor6374.websnapshot.messaging.api.dto.SnapshotDto;
import com.github.viktor6374.websnapshot.messaging.api.port.SnapshotPort;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DiffControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SnapshotPort snapshotPort;

    @Test
    void compare_returnsStructuredDiffWhenVersionsDiffer() throws Exception {
        UUID leftVersionId = UUID.randomUUID();
        UUID rightVersionId = UUID.randomUUID();

        when(snapshotPort.getSnapshot(leftVersionId)).thenReturn(new SnapshotDto(
                leftVersionId,
                "https://example.com",
                "line1\nold",
                Instant.parse("2026-07-12T10:00:00Z")
        ));
        when(snapshotPort.getSnapshot(rightVersionId)).thenReturn(new SnapshotDto(
                rightVersionId,
                "https://example.com",
                "line1\nnew",
                Instant.parse("2026-07-12T11:00:00Z")
        ));

        mockMvc.perform(get("/api/v1/diff")
                        .param("leftVersionId", leftVersionId.toString())
                        .param("rightVersionId", rightVersionId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leftVersionId", is(leftVersionId.toString())))
                .andExpect(jsonPath("$.rightVersionId", is(rightVersionId.toString())))
                .andExpect(jsonPath("$.hasChanges", is(true)))
                .andExpect(jsonPath("$.totalChanges", is(1)))
                .andExpect(jsonPath("$.changes", hasSize(1)))
                .andExpect(jsonPath("$.changes[0].type", is("CHANGED")))
                .andExpect(jsonPath("$.changes[0].oldText", is("old")))
                .andExpect(jsonPath("$.changes[0].newText", is("new")));
    }

    @Test
    void compare_returnsNoChangesForIdenticalVersions() throws Exception {
        UUID versionId = UUID.randomUUID();
        SnapshotDto snapshot = new SnapshotDto(
                versionId,
                "https://example.com",
                "<html>same</html>",
                Instant.parse("2026-07-12T10:00:00Z")
        );

        when(snapshotPort.getSnapshot(versionId)).thenReturn(snapshot);

        mockMvc.perform(get("/api/v1/diff")
                        .param("leftVersionId", versionId.toString())
                        .param("rightVersionId", versionId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasChanges", is(false)))
                .andExpect(jsonPath("$.totalChanges", is(0)))
                .andExpect(jsonPath("$.changes", hasSize(0)));
    }
}
