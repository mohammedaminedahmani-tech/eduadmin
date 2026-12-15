package org.sid.dto;

import java.time.LocalDateTime;

import org.sid.entites.Notification;

public record NotificationDto(Long id, String message, LocalDateTime createdAt, boolean read) {

    public static NotificationDto from(Notification n) {
        return new NotificationDto(n.getId(), n.getMessage(), n.getCreatedAt(), n.isRead());
    }
}
