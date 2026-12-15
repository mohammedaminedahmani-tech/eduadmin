package org.sid.service;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Map;

import org.sid.dto.PageQuery;
import org.sid.dto.PageResponse;
import org.sid.dto.UserDto;
import org.sid.dto.UserRequest;
import org.sid.entites.AppUser;
import org.sid.entites.Role;
import org.sid.entites.Student;
import org.sid.exception.BusinessException;
import org.sid.exception.InvalidInputException;
import org.sid.exception.NotFoundException;
import org.sid.repository.AppUserRepository;
import org.sid.repository.StudentRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

/** Gestion des comptes par l'administrateur. Un compte n'est jamais supprimé, seulement désactivé. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class UserService {

    private static final Map<String, String> SORT_COLUMNS = Map.of(
            "email", "email", "fullName", "fullName", "role", "role", "createdAt", "createdAt");

    private final AppUserRepository userRepository;
    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserService currentUserService;

    public PageResponse<UserDto> search(String search, Role role, Boolean enabled, PageQuery query) {
        return PageResponse.of(userRepository.search(PageQuery.like(search), role, enabled,
                query.toPageable(SORT_COLUMNS, "fullName,asc")), UserDto::from);
    }

    public UserDto findById(Long id) {
        return UserDto.from(get(id));
    }

    @Transactional
    public UserDto create(UserRequest request) {
        if (request.password() == null || request.password().isBlank()) {
            throw new InvalidInputException("Le mot de passe est obligatoire");
        }
        AppUser user = AppUser.builder().createdAt(LocalDateTime.now()).build();
        fill(user, request);
        return UserDto.from(userRepository.save(user));
    }

    @Transactional
    public UserDto update(Long id, UserRequest request) {
        AppUser user = get(id);
        if (isCurrentUser(user) && request.role() != user.getRole()) {
            throw new BusinessException("Vous ne pouvez pas changer votre propre rôle");
        }
        fill(user, request);
        return UserDto.from(user);
    }

    @Transactional
    public UserDto setEnabled(Long id, boolean enabled) {
        AppUser user = get(id);
        if (isCurrentUser(user) && !enabled) {
            throw new BusinessException("Vous ne pouvez pas désactiver votre propre compte");
        }
        user.setEnabled(enabled);
        return UserDto.from(user);
    }

    private void fill(AppUser user, UserRequest request) {
        String email = request.email().toLowerCase(Locale.ROOT);
        if (!email.equals(user.getEmail()) && userRepository.existsByEmail(email)) {
            throw new BusinessException("Un compte existe déjà avec l'email " + email);
        }
        Student student = findStudent(user, request);
        user.setEmail(email);
        user.setFullName(request.fullName().trim());
        user.setRole(request.role());
        user.setStudent(student);
        if (request.password() != null && !request.password().isBlank()) {
            user.setPassword(passwordEncoder.encode(request.password()));
        }
    }

    private Student findStudent(AppUser user, UserRequest request) {
        boolean hasCode = request.studentCode() != null && !request.studentCode().isBlank();
        if (request.role() != Role.ETUDIANT) {
            if (hasCode) {
                throw new InvalidInputException("Le code étudiant est réservé aux comptes étudiants");
            }
            return null;
        }
        if (!hasCode) {
            throw new InvalidInputException("Le code étudiant est obligatoire pour un compte étudiant");
        }
        Student student = studentRepository.findByCode(request.studentCode().trim())
                .orElseThrow(() -> new InvalidInputException("Aucun étudiant avec le code " + request.studentCode()));
        userRepository.findByStudentId(student.getId())
                .filter(other -> !other.getId().equals(user.getId()))
                .ifPresent(other -> {
                    throw new BusinessException("Cet étudiant possède déjà un compte");
                });
        return student;
    }

    private boolean isCurrentUser(AppUser user) {
        return currentUserService.get().getId().equals(user.getId());
    }

    private AppUser get(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new NotFoundException("Compte introuvable"));
    }
}
