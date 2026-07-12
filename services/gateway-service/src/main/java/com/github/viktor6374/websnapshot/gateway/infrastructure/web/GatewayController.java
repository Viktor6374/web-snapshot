package com.github.viktor6374.websnapshot.gateway.infrastructure.web;

import com.github.viktor6374.websnapshot.gateway.application.GatewayService;
import com.github.viktor6374.websnapshot.messaging.api.dto.CaptureRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.CaptureResponse;
import com.github.viktor6374.websnapshot.messaging.api.dto.CreateSnapshotJobRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.DiffResult;
import com.github.viktor6374.websnapshot.messaging.api.dto.SnapshotJobDto;
import com.github.viktor6374.websnapshot.messaging.api.dto.SnapshotVersionDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Gateway", description = "Public API for web snapshot system")
public class GatewayController {

    private final GatewayService gatewayService;

    public GatewayController(GatewayService gatewayService) {
        this.gatewayService = gatewayService;
    }

    @PostMapping("/snapshots")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a monitoring snapshot job")
    public SnapshotJobDto createSnapshotJob(@Valid @RequestBody CreateSnapshotJobRequest request) {
        return gatewayService.createSnapshotJob(request);
    }

    @GetMapping("/snapshots/{id}")
    @Operation(summary = "Get snapshot job by id")
    public SnapshotJobDto getSnapshotJob(@PathVariable UUID id) {
        return gatewayService.getSnapshotJob(id);
    }

    @GetMapping("/snapshots/{id}/versions")
    @Operation(summary = "List all saved versions for a snapshot job")
    public List<SnapshotVersionDto> getSnapshotVersions(@PathVariable UUID id) {
        return gatewayService.getSnapshotVersions(id);
    }

    @PostMapping("/snapshots/{id}/pause")
    @Operation(summary = "Pause scheduled scanning")
    public SnapshotJobDto pauseSnapshotJob(@PathVariable UUID id) {
        return gatewayService.pauseSnapshotJob(id);
    }

    @PostMapping("/snapshots/{id}/resume")
    @Operation(summary = "Resume scheduled scanning")
    public SnapshotJobDto resumeSnapshotJob(@PathVariable UUID id) {
        return gatewayService.resumeSnapshotJob(id);
    }

    @PostMapping("/captures")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Request a web page capture")
    public CaptureResponse capture(@RequestBody CaptureRequest request) {
        return gatewayService.capture(request);
    }

    @GetMapping("/diff")
    @Operation(
            summary = "Compare two snapshot versions",
            description = "Proxies diff request to diff-service"
    )
    @ApiResponse(
            responseCode = "200",
            description = "Diff computed successfully",
            content = @Content(schema = @Schema(implementation = DiffResult.class))
    )
    public DiffResult compare(
            @Parameter(description = "Left snapshot version id", required = true)
            @RequestParam UUID leftVersionId,
            @Parameter(description = "Right snapshot version id", required = true)
            @RequestParam UUID rightVersionId
    ) {
        return gatewayService.compare(leftVersionId, rightVersionId);
    }
}
