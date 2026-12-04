package org.sid.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ProgramRequest(
        @NotBlank(message = "Le code est obligatoire")
        @Pattern(regexp = "[A-Za-z0-9-]{0,20}", message = "Le code contient au plus 20 lettres, chiffres ou tirets")
        String code,

        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 120, message = "120 caractères maximum")
        String name,

        @Size(max = 500, message = "500 caractères maximum")
        String description,

        @NotNull(message = "La capacité est obligatoire")
        @Min(value = 1, message = "La capacité doit être d'au moins 1")
        Integer capacity,

        @NotNull(message = "Les frais sont obligatoires")
        @Positive(message = "Les frais doivent être supérieurs à zéro")
        @Digits(integer = 8, fraction = 2, message = "Montant invalide")
        BigDecimal annualFees,

        @NotNull(message = "Précisez si la filière est active")
        Boolean active) {
}
