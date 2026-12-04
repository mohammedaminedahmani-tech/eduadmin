package org.sid.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Données reçues pour créer un étudiant. programId est le code de la filière (ex : GLSID). */
public record StudentRequest(
        @NotBlank @Size(max = 20) String code,
        @NotBlank @Size(max = 60) String firstName,
        @NotBlank @Size(max = 60) String lastName,
        String programId) {
}
