package com.github.viktor6374.websnapshot.fetcher.application;

import com.github.viktor6374.websnapshot.fetcher.domain.PageFetchException;
import com.github.viktor6374.websnapshot.fetcher.infrastructure.metrics.FetcherMetrics;
import com.github.viktor6374.websnapshot.messaging.api.dto.CompleteSnapshotJobRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.FailSnapshotJobRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.ProcessSnapshotJobRequest;
import com.github.viktor6374.websnapshot.messaging.api.port.SnapshotPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;
import java.util.function.Supplier;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SnapshotJobProcessorTest {

    @Mock
    private WebPageFetcher webPageFetcher;

    @Mock
    private SnapshotPort snapshotPort;

    @Mock
    private FetcherMetrics fetcherMetrics;

    @InjectMocks
    private SnapshotJobProcessor snapshotJobProcessor;

    @BeforeEach
    void setUp() {
        lenient().when(fetcherMetrics.recordDownload(any())).thenAnswer(invocation -> {
            Supplier<?> supplier = invocation.getArgument(0);
            return supplier.get();
        });
    }

    @Test
    void process_completesJobWhenPageFetchedSuccessfully() {
        UUID jobId = UUID.randomUUID();
        ProcessSnapshotJobRequest job = new ProcessSnapshotJobRequest(jobId, "https://example.com");
        when(webPageFetcher.fetchHtml("https://example.com")).thenReturn("<html>ok</html>");

        snapshotJobProcessor.process(job);

        verify(snapshotPort).completeSnapshotJob(eq(jobId), any(CompleteSnapshotJobRequest.class));
        verify(fetcherMetrics).recordCompleted();
    }

    @Test
    void process_failsJobWhenPageFetchFails() {
        UUID jobId = UUID.randomUUID();
        ProcessSnapshotJobRequest job = new ProcessSnapshotJobRequest(jobId, "https://example.com");
        when(webPageFetcher.fetchHtml("https://example.com"))
                .thenThrow(new PageFetchException("HTTP error 404"));

        snapshotJobProcessor.process(job);

        verify(snapshotPort).failSnapshotJob(eq(jobId), any(FailSnapshotJobRequest.class));
        verify(fetcherMetrics).recordFailed();
    }

    @Test
    void process_failsJobWhenSnapshotServiceFails() {
        UUID jobId = UUID.randomUUID();
        ProcessSnapshotJobRequest job = new ProcessSnapshotJobRequest(jobId, "https://example.com");
        when(webPageFetcher.fetchHtml("https://example.com")).thenReturn("<html>ok</html>");
        doThrow(new RuntimeException("snapshot unavailable"))
                .when(snapshotPort).completeSnapshotJob(eq(jobId), any(CompleteSnapshotJobRequest.class));

        snapshotJobProcessor.process(job);

        verify(snapshotPort).failSnapshotJob(eq(jobId), any(FailSnapshotJobRequest.class));
        verify(fetcherMetrics).recordFailed();
    }

    @Test
    void process_doesNotCrashWhenFailureReportAlsoFails() {
        UUID jobId = UUID.randomUUID();
        ProcessSnapshotJobRequest job = new ProcessSnapshotJobRequest(jobId, "https://example.com");
        when(webPageFetcher.fetchHtml("https://example.com"))
                .thenThrow(new PageFetchException("HTTP error 404"));
        doThrow(new RuntimeException("snapshot unavailable"))
                .when(snapshotPort).failSnapshotJob(eq(jobId), any(FailSnapshotJobRequest.class));

        snapshotJobProcessor.process(job);

        verify(fetcherMetrics).recordFailed();
    }
}
