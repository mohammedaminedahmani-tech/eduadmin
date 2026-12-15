package org.sid.service;

import java.time.LocalDateTime;
import java.util.List;

import org.sid.dto.AuditLogDto;
import org.sid.entites.AppUser;
import org.sid.entites.AuditAction;
import org.sid.entites.AuditLog;
import org.sid.entites.Enrollment;
import org.sid.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

/** Historique des dossiers : auteur, date et action. */
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    @Transactional
    public void record(AppUser author, AuditAction action, Enrollment enrollment, String details) {
        auditLogRepository.save(AuditLog.builder()
                .author(author).action(action).enrollment(enrollment)
                .details(details).createdAt(LocalDateTime.now())
                .build());
    }

    @Transactional(readOnly = true)
    public List<AuditLogDto> history(Long enrollmentId) {
        return auditLogRepository.findByEnrollmentIdOrderByCreatedAtAscIdAsc(enrollmentId)
                .stream().map(AuditLogDto::from).toList();
    }
}
