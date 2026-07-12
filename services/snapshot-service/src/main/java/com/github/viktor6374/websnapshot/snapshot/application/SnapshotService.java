package com.github.viktor6374.websnapshot.snapshot.application;

import com.github.viktor6374.websnapshot.messaging.api.dto.SnapshotDto;
import com.github.viktor6374.websnapshot.messaging.api.dto.SnapshotVersionDto;
import com.github.viktor6374.websnapshot.snapshot.domain.ContentHash;
import com.github.viktor6374.websnapshot.snapshot.domain.Snapshot;
import com.github.viktor6374.websnapshot.snapshot.infrastructure.persistence.SnapshotRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class SnapshotService {

    private final SnapshotRepository snapshotRepository;

    public SnapshotService(SnapshotRepository snapshotRepository) {
        this.snapshotRepository = snapshotRepository;
    }

    @Transactional(readOnly = true)
    public SnapshotDto getSnapshot(UUID id) {
        Snapshot snapshot = snapshotRepository.findById(id)
                .orElseThrow(() -> new SnapshotNotFoundException(id));
        return toDto(snapshot);
    }

    @Transactional
    public SnapshotDto storeSnapshot(SnapshotDto snapshotDto) {
        String contentHash = snapshotDto.content() != null
                ? ContentHash.sha256(snapshotDto.content())
                : "unknown";
        UUID id = snapshotDto.id() != null ? snapshotDto.id() : UUID.randomUUID();
        Snapshot snapshot = new Snapshot(
                id,
                null,
                snapshotDto.url(),
                snapshotDto.content(),
                contentHash,
                snapshotDto.capturedAt()
        );
        Snapshot saved = snapshotRepository.save(snapshot);
        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public Optional<Snapshot> findLatestVersion(UUID jobId) {
        return snapshotRepository.findFirstByJobIdOrderByCapturedAtDesc(jobId);
    }

    @Transactional
    public Snapshot storeVersion(UUID jobId, String url, String content, Instant capturedAt) {
        String contentHash = ContentHash.sha256(content);
        Snapshot snapshot = new Snapshot(
                UUID.randomUUID(),
                jobId,
                url,
                content,
                contentHash,
                capturedAt
        );
        return snapshotRepository.save(snapshot);
    }

    @Transactional(readOnly = true)
    public List<SnapshotVersionDto> getVersions(UUID jobId) {
        return snapshotRepository.findByJobIdOrderByCapturedAtDesc(jobId).stream()
                .map(snapshot -> new SnapshotVersionDto(
                        snapshot.getId(),
                        snapshot.getJobId(),
                        snapshot.getCapturedAt(),
                        snapshot.getContentHash()
                ))
                .toList();
    }

    private SnapshotDto toDto(Snapshot snapshot) {
        return new SnapshotDto(
                snapshot.getId(),
                snapshot.getUrl(),
                snapshot.getContent(),
                snapshot.getCapturedAt()
        );
    }
}
