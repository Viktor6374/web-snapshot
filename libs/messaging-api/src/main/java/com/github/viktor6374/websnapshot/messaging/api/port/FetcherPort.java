package com.github.viktor6374.websnapshot.messaging.api.port;

import com.github.viktor6374.websnapshot.messaging.api.dto.CaptureRequest;
import com.github.viktor6374.websnapshot.messaging.api.dto.CaptureResponse;
import com.github.viktor6374.websnapshot.messaging.api.dto.ProcessSnapshotJobRequest;

public interface FetcherPort {

    CaptureResponse capture(CaptureRequest request);

    void submitSnapshotJob(ProcessSnapshotJobRequest request);
}
