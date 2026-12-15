package org.sid.dto;

import jakarta.validation.constraints.NotNull;

public record EnabledRequest(@NotNull(message = "Valeur obligatoire") Boolean enabled) {
}
