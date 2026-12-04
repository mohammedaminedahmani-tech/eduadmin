package org.sid.dto;

import java.time.LocalDateTime;

import org.sid.entites.AuditAction;
import org.sid.entites.AuditLog;

public record AuditLogDto(Long id, AuditAction action, String author, String details, LocalDateTime createdAt) {

    public static AuditLogDto from(AuditLog a) {
        return new AuditLogDto(a.getId(), a.getAction(), a.getAuthor().getFullName(), a.getDetails(), a.getCreatedAt());
    }
}
