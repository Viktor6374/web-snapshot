package com.github.viktor6374.websnapshot.snapshot.infrastructure.persistence;

import com.github.viktor6374.websnapshot.snapshot.domain.JobStatus;
import com.github.viktor6374.websnapshot.snapshot.domain.SnapshotJob;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;

public interface SnapshotJobRepository extends JpaRepository<SnapshotJob, UUID> {

    @Query(value = """
            SELECT id FROM snapshot_jobs
            WHERE active = true
              AND status IN ('PENDING', 'ACTIVE', 'FAILED')
              AND (status = 'PENDING' OR next_scan_at <= CURRENT_TIMESTAMP)
            ORDER BY
              CASE WHEN status = 'PENDING' THEN 0 ELSE 1 END,
              next_scan_at
            LIMIT :limit
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<UUID> findSchedulableJobIdsForUpdate(@Param("limit") int limit);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE snapshot_jobs
            SET status = :newStatus, updated_at = CURRENT_TIMESTAMP
            WHERE id = :id AND status = :expectedStatus
            """, nativeQuery = true)
    int updateStatusIfMatches(@Param("id") UUID id,
                              @Param("expectedStatus") String expectedStatus,
                              @Param("newStatus") String newStatus);

    long countByStatus(JobStatus status);

    @Query(value = """
            SELECT id FROM snapshot_jobs
            WHERE status = 'IN_PROGRESS'
              AND updated_at < :cutoff
            ORDER BY updated_at
            LIMIT :limit
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<UUID> findStalledInProgressJobIdsForUpdate(@Param("cutoff") Timestamp cutoff,
                                                    @Param("limit") int limit);
}
