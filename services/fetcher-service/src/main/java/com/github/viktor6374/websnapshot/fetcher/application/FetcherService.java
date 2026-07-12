package com.github.viktor6374.websnapshot.fetcher.application;

import com.github.viktor6374.websnapshot.fetcher.domain.CaptureJob;
import com.github.viktor6374.websnapshot.messaging.api.dto.CaptureRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.CaptureResponse;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class FetcherService {

    public CaptureResponse capture(CaptureRequest request) {
        UUID jobId = UUID.randomUUID();
        CaptureJob job = new CaptureJob(jobId, request.url(), "ACCEPTED");
        return new CaptureResponse(job.getJobId(), job.getStatus());
    }
}
