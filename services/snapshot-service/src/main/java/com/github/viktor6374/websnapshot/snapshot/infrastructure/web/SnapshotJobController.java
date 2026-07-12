package com.github.viktor6374.websnapshot.snapshot.infrastructure.web;

import com.github.viktor6374.websnapshot.messaging.api.dto.CompleteSnapshotJobRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.CreateSnapshotJobRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.FailSnapshotJobRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.SnapshotJobDto;
import com.github.viktor6374.websnapshot.messaging.api.dto.SnapshotVersionDto;
import com.github.viktor6374.websnapshot.snapshot.application.SnapshotJobService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/snapshots")
@Tag(name = "Snapshot Jobs", description = "Snapshot job management API")
public class SnapshotJobController {

    private final SnapshotJobService snapshotJobService;

    public SnapshotJobController(SnapshotJobService snapshotJobService) {
        this.snapshotJobService = snapshotJobService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            summary = "Create a snapshot job",
            description = "Creates a monitoring job with PENDING status"
    )
    @ApiResponse(
            responseCode = "201",
            description = "Snapshot job created",
            content = @Content(schema = @Schema(implementation = SnapshotJobDto.class))
    )
    @ApiResponse(responseCode = "400", description = "Invalid request")
    public SnapshotJobDto createSnapshotJob(@Valid @RequestBody CreateSnapshotJobRequest request) {
        return snapshotJobService.createJob(request);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get snapshot job by id")
    public SnapshotJobDto getSnapshotJob(@PathVariable UUID id) {
        return snapshotJobService.getJob(id);
    }

    @GetMapping("/{id}/versions")
    @Operation(summary = "List all saved versions for a snapshot job")
    public List<SnapshotVersionDto> getSnapshotVersions(@PathVariable UUID id) {
        return snapshotJobService.getVersions(id);
    }

    @PostMapping("/{id}/pause")
    @Operation(summary = "Pause scheduled scanning for a snapshot job")
    public SnapshotJobDto pauseSnapshotJob(@PathVariable UUID id) {
        return snapshotJobService.pauseJob(id);
    }

    @PostMapping("/{id}/resume")
    @Operation(summary = "Resume scheduled scanning for a snapshot job")
    public SnapshotJobDto resumeSnapshotJob(@PathVariable UUID id) {
        return snapshotJobService.resumeJob(id);
    }

    @PostMapping("/{id}/complete")
    @Operation(summary = "Complete a scan and store page content if changed")
    public SnapshotJobDto completeSnapshotJob(@PathVariable UUID id,
                                              @Valid @RequestBody CompleteSnapshotJobRequest request) {
        return snapshotJobService.completeJob(id, request);
    }

    @PostMapping("/{id}/fail")
    @Operation(summary = "Mark snapshot job scan as failed")
    public SnapshotJobDto failSnapshotJob(@PathVariable UUID id,
                                          @Valid @RequestBody FailSnapshotJobRequest request) {
        return snapshotJobService.failJob(id, request.errorMessage());
    }
}
