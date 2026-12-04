package org.sid.config;

import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;

/** Titre de la documentation Swagger et bouton « Authorize » pour y coller le jeton. */
@Configuration
@OpenAPIDefinition(
        info = @Info(title = "Gestion des inscriptions universitaires", version = "1.0",
                description = "Inscriptions, paiements et suivi des dossiers étudiants"),
        security = @SecurityRequirement(name = "jwt"))
@SecurityScheme(name = "jwt", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
}
