package com.github.viktor6374.websnapshot.snapshot.infrastructure.web;

import com.github.viktor6374.websnapshot.messaging.api.dto.SnapshotDto;
import com.github.viktor6374.websnapshot.snapshot.application.SnapshotService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/snapshot-contents")
@Tag(name = "Snapshot Contents", description = "Stored snapshot content API")
public class SnapshotController {

    private final SnapshotService snapshotService;

    public SnapshotController(SnapshotService snapshotService) {
        this.snapshotService = snapshotService;
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get snapshot content by id")
    public SnapshotDto getSnapshot(@PathVariable UUID id) {
        return snapshotService.getSnapshot(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Store snapshot content")
    public SnapshotDto storeSnapshot(@RequestBody SnapshotDto snapshot) {
        return snapshotService.storeSnapshot(snapshot);
    }
}
