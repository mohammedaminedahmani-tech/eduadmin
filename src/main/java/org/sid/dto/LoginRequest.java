package org.sid.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(@NotBlank String email, @NotBlank String password) {

    /** Évite que le mot de passe apparaisse dans les logs. */
    @Override
    public String toString() {
        return "LoginRequest[email=" + email + "]";
    }
}
