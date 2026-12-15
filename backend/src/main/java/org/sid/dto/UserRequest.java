package org.sid.dto;

import org.sid.entites.Role;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Création ou modification d'un compte.
 * Le mot de passe est obligatoire à la création ; absent en modification, il ne change pas.
 * studentCode est obligatoire pour un compte ETUDIANT, et réservé à ce rôle.
 */
public record UserRequest(
        @NotBlank(message = "L'email est obligatoire")
        @Email(message = "Email invalide")
        @Size(max = 120, message = "120 caractères maximum")
        String email,

        @NotBlank(message = "Le nom complet est obligatoire")
        @Size(max = 120, message = "120 caractères maximum")
        String fullName,

        @NotNull(message = "Le rôle est obligatoire")
        Role role,

        @Size(min = 8, max = 72, message = "Le mot de passe contient 8 à 72 caractères")
        String password,

        String studentCode) {

    /** Évite que le mot de passe apparaisse dans les logs. */
    @Override
    public String toString() {
        return "UserRequest[email=" + email + ", role=" + role + "]";
    }
}
