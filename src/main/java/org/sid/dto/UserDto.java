package org.sid.dto;

import org.sid.entites.AppUser;
import org.sid.entites.Role;

/** Profil d'un utilisateur, sans son mot de passe. */
public record UserDto(Long id, String email, String fullName, Role role, boolean enabled, String studentCode) {

    public static UserDto from(AppUser u) {
        return new UserDto(u.getId(), u.getEmail(), u.getFullName(), u.getRole(), u.isEnabled(),
                u.getStudent() == null ? null : u.getStudent().getCode());
    }
}
