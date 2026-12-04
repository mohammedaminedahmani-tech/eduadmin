package org.sid.service;

import java.time.LocalDateTime;
import java.util.Map;

import org.sid.dto.NotificationDto;
import org.sid.dto.PageQuery;
import org.sid.dto.PageResponse;
import org.sid.entites.AppUser;
import org.sid.entites.Notification;
import org.sid.entites.Role;
import org.sid.entites.Student;
import org.sid.exception.NotFoundException;
import org.sid.repository.AppUserRepository;
import org.sid.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final AppUserRepository userRepository;
    private final CurrentUserService currentUserService;

    // ----- Envoi -----

    /** Prévient tous les comptes actifs d'un rôle. */
    @Transactional
    public void notifyRole(Role role, String message) {
        userRepository.findByRoleAndEnabledTrue(role).forEach(user -> send(user, message));
    }

    /** Prévient l'étudiant, s'il possède un compte. */
    @Transactional
    public void notifyStudent(Student student, String message) {
        userRepository.findByStudentId(student.getId()).ifPresent(user -> send(user, message));
    }

    private void send(AppUser recipient, String message) {
        notificationRepository.save(Notification.builder()
                .recipient(recipient).message(message).createdAt(LocalDateTime.now()).build());
    }

    // ----- Consultation : chacun ne voit que ses notifications -----

    public PageResponse<NotificationDto> findMine(boolean unreadOnly, PageQuery query) {
        return PageResponse.of(notificationRepository.findForUser(currentUserService.get().getId(), unreadOnly,
                query.toPageable(Map.of("createdAt", "createdAt"), "createdAt,desc")), NotificationDto::from);
    }

    public long countMyUnread() {
        return notificationRepository.countByRecipientIdAndReadFalse(currentUserService.get().getId());
    }

    @Transactional
    public void markAsRead(Long id) {
        notificationRepository.findByIdAndRecipientId(id, currentUserService.get().getId())
                .orElseThrow(() -> new NotFoundException("Notification introuvable"))
                .setRead(true);
    }

    @Transactional
    public void markAllAsRead() {
        notificationRepository.markAllAsRead(currentUserService.get().getId());
    }
}
