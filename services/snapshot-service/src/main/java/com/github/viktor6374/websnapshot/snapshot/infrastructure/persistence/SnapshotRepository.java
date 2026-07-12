package com.github.viktor6374.websnapshot.snapshot.infrastructure.persistence;

import com.github.viktor6374.websnapshot.snapshot.domain.Snapshot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SnapshotRepository extends JpaRepository<Snapshot, UUID> {

    Optional<Snapshot> findFirstByJobIdOrderByCapturedAtDesc(UUID jobId);

    List<Snapshot> findByJobIdOrderByCapturedAtDesc(UUID jobId);
}
