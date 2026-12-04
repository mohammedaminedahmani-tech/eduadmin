package org.sid.dto;

import jakarta.validation.constraints.NotNull;

/** Demande d'inscription. L'étudiant est celui du compte connecté. */
public record EnrollmentRequest(
        @NotNull(message = "La filière est obligatoire") Long programId,
        @NotNull(message = "L'année universitaire est obligatoire") Long academicYearId) {
}
