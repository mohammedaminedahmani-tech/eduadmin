package org.sid.repository;

import java.util.List;

import org.sid.entites.AuditLog;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    @EntityGraph(attributePaths = "author")
    List<AuditLog> findByEnrollmentIdOrderByCreatedAtAscIdAsc(Long enrollmentId);
}
