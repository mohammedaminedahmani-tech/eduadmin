package org.sid.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record AcademicYearRequest(
        @NotNull(message = "Le libellé est obligatoire")
        @Pattern(regexp = "\\d{4}-\\d{4}", message = "Format attendu : 2026-2027")
        String label,

        @NotNull(message = "La date de début est obligatoire")
        LocalDate startDate,

        @NotNull(message = "La date de fin est obligatoire")
        LocalDate endDate,

        @NotNull(message = "Précisez si les inscriptions sont ouvertes")
        Boolean enrollmentOpen) {
}
