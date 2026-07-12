package com.github.viktor6374.websnapshot.fetcher.infrastructure.web;

import com.github.viktor6374.websnapshot.fetcher.application.FetcherService;
import com.github.viktor6374.websnapshot.messaging.api.dto.CaptureRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.CaptureResponse;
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
@RequestMapping("/api/v1/captures")
@Tag(name = "Fetcher", description = "Legacy capture API")
public class FetcherController {

    private final FetcherService fetcherService;

    public FetcherController(FetcherService fetcherService) {
        this.fetcherService = fetcherService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Capture a web page (legacy)")
    public CaptureResponse capture(@Valid @RequestBody CaptureRequest request) {
        return fetcherService.capture(request);
    }
}
