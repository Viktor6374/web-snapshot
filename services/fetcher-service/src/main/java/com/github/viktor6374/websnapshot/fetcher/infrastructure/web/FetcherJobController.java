package com.github.viktor6374.websnapshot.fetcher.infrastructure.web;

import com.github.viktor6374.websnapshot.fetcher.application.FetcherJobDispatcher;
import com.github.viktor6374.websnapshot.messaging.api.dto.ProcessSnapshotJobRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/jobs")
@Tag(name = "Fetcher Jobs", description = "Async snapshot job processing API")
public class FetcherJobController {

    private final FetcherJobDispatcher fetcherJobDispatcher;

    public FetcherJobController(FetcherJobDispatcher fetcherJobDispatcher) {
        this.fetcherJobDispatcher = fetcherJobDispatcher;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Submit a snapshot job for async processing")
    public void submitJob(@Valid @RequestBody ProcessSnapshotJobRequest request) {
        fetcherJobDispatcher.submit(request);
    }
}
