package org.sid.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectionRequest(
        @NotBlank(message = "Le motif est obligatoire")
        @Size(max = 300, message = "300 caractères maximum")
        String reason) {
}
