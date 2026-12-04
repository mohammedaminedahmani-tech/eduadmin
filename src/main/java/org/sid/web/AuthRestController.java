package org.sid.web;

import org.sid.dto.LoginRequest;
import org.sid.dto.LoginResponse;
import org.sid.dto.UserDto;
import org.sid.service.AuthService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthRestController {

    private final AuthService authService;

    @PostMapping("/login")
    @SecurityRequirements // accessible sans jeton dans Swagger
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    /** Profil de l'utilisateur connecté. */
    @GetMapping("/me")
    public UserDto me(Authentication authentication) {
        return authService.profile(authentication.getName());
    }
}
