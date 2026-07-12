package com.github.viktor6374.websnapshot.diff.infrastructure.web;

import com.github.viktor6374.websnapshot.diff.application.DiffService;
import com.github.viktor6374.websnapshot.messaging.api.dto.DiffResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Diff", description = "Snapshot version comparison API")
public class DiffController {

    private final DiffService diffService;

    public DiffController(DiffService diffService) {
        this.diffService = diffService;
    }

    @GetMapping("/diff")
    @Operation(
            summary = "Compare two snapshot versions",
            description = "Fetches two snapshot versions and returns a structured textual diff"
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
        return diffService.compare(leftVersionId, rightVersionId);
    }
}
