package com.github.viktor6374.websnapshot.fetcher.application;

import com.github.viktor6374.websnapshot.messaging.api.dto.ProcessSnapshotJobRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class FetcherJobDispatcherTest {

    @Mock
    private SnapshotJobProcessor snapshotJobProcessor;

    private ThreadPoolExecutor executor;
    private FetcherJobDispatcher fetcherJobDispatcher;

    @BeforeEach
    void setUpExecutor() {
        executor = new ThreadPoolExecutor(
                1,
                1,
                0,
                TimeUnit.SECONDS,
                new LinkedBlockingQueue<>()
        );
        fetcherJobDispatcher = new FetcherJobDispatcher(executor, snapshotJobProcessor);
    }

    @Test
    void submit_enqueuesJobForThreadPoolProcessing() throws Exception {
        UUID jobId = UUID.randomUUID();
        ProcessSnapshotJobRequest job = new ProcessSnapshotJobRequest(jobId, "https://example.com");

        fetcherJobDispatcher.submit(job);

        Thread.sleep(200);
        verify(snapshotJobProcessor).process(job);
        executor.shutdown();
    }

    @Test
    void submit_ignoresDuplicateJobIdWhileInFlight() throws Exception {
        UUID jobId = UUID.randomUUID();
        ProcessSnapshotJobRequest job = new ProcessSnapshotJobRequest(jobId, "https://example.com");

        fetcherJobDispatcher.submit(job);
        fetcherJobDispatcher.submit(job);

        Thread.sleep(200);
        verify(snapshotJobProcessor, times(1)).process(job);
        executor.shutdown();
    }
}
