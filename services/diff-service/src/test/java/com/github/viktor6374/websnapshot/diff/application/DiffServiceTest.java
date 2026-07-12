package com.github.viktor6374.websnapshot.diff.application;

import com.github.viktor6374.websnapshot.diff.infrastructure.metrics.DiffMetrics;
import com.github.viktor6374.websnapshot.messaging.api.dto.DiffChangeDto;
import com.github.viktor6374.websnapshot.messaging.api.dto.DiffResult;
import com.github.viktor6374.websnapshot.messaging.api.dto.SnapshotDto;
import com.github.viktor6374.websnapshot.messaging.api.port.SnapshotPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DiffServiceTest {

    @Mock
    private SnapshotPort snapshotPort;

    @Mock
    private DiffMetrics diffMetrics;

    @InjectMocks
    private DiffService diffService;

    @BeforeEach
    void setUp() {
        lenient().when(diffMetrics.recordCompute(any())).thenAnswer(invocation -> {
            Supplier<?> supplier = invocation.getArgument(0);
            return supplier.get();
        });
    }

    @Test
    void compare_returnsStructuredResult() {
        UUID leftId = UUID.randomUUID();
        UUID rightId = UUID.randomUUID();

        when(snapshotPort.getSnapshot(leftId)).thenReturn(new SnapshotDto(
                leftId, "https://example.com", "a\nold", Instant.now()
        ));
        when(snapshotPort.getSnapshot(rightId)).thenReturn(new SnapshotDto(
                rightId, "https://example.com", "a\nnew", Instant.now()
        ));

        DiffResult result = diffService.compare(leftId, rightId);

        assertThat(result.leftVersionId()).isEqualTo(leftId);
        assertThat(result.rightVersionId()).isEqualTo(rightId);
        assertThat(result.hasChanges()).isTrue();
        assertThat(result.totalChanges()).isEqualTo(1);
        assertThat(result.changes()).extracting(DiffChangeDto::type).containsExactly("CHANGED");
    }
}
