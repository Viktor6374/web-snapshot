package com.github.viktor6374.websnapshot.diff.application;

import com.github.viktor6374.websnapshot.diff.domain.TextDiffEngine;
import com.github.viktor6374.websnapshot.diff.infrastructure.metrics.DiffMetrics;
import com.github.viktor6374.websnapshot.messaging.api.dto.DiffChangeDto;
import com.github.viktor6374.websnapshot.messaging.api.dto.DiffResult;
import com.github.viktor6374.websnapshot.messaging.api.dto.SnapshotDto;
import com.github.viktor6374.websnapshot.messaging.api.port.SnapshotPort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class DiffService {

    private final SnapshotPort snapshotPort;
    private final DiffMetrics diffMetrics;

    public DiffService(SnapshotPort snapshotPort, DiffMetrics diffMetrics) {
        this.snapshotPort = snapshotPort;
        this.diffMetrics = diffMetrics;
    }

    public DiffResult compare(UUID leftVersionId, UUID rightVersionId) {
        return diffMetrics.recordCompute(() -> {
            SnapshotDto left = snapshotPort.getSnapshot(leftVersionId);
            SnapshotDto right = snapshotPort.getSnapshot(rightVersionId);

            List<DiffChangeDto> changes = TextDiffEngine.computeChanges(left.content(), right.content());
            boolean hasChanges = !changes.isEmpty();

            return new DiffResult(
                    leftVersionId,
                    rightVersionId,
                    hasChanges,
                    changes.size(),
                    changes
            );
        });
    }
}
