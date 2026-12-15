package org.sid.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Données d'un étudiant. Sa filière n'est pas saisie : elle vient de son inscription acceptée. */
public record StudentRequest(
        @NotBlank(message = "Le code est obligatoire")
        @Pattern(regexp = "[A-Za-z0-9-]{0,20}", message = "Le code contient au plus 20 lettres, chiffres ou tirets")
        String code,

        @NotBlank(message = "Le prénom est obligatoire")
        @Size(max = 60, message = "60 caractères maximum")
        String firstName,

        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 60, message = "60 caractères maximum")
        String lastName,

        @NotBlank(message = "L'email est obligatoire")
        @Email(message = "Email invalide")
        @Size(max = 120, message = "120 caractères maximum")
        String email,

        @Pattern(regexp = "^$|^\\+?[0-9 ]{8,19}$", message = "Numéro de téléphone invalide")
        String phone,

        @Past(message = "La date de naissance doit être passée")
        LocalDate birthDate) {
}
