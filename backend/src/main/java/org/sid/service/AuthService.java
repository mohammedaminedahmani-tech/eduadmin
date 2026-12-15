package org.sid.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

import org.sid.dto.LoginRequest;
import org.sid.dto.LoginResponse;
import org.sid.dto.UserDto;
import org.sid.entites.AppUser;
import org.sid.repository.AppUserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final AppUserRepository userRepository;
    private final JwtEncoder jwtEncoder;
    private final Duration tokenDuration;

    public AuthService(AuthenticationManager authenticationManager, AppUserRepository userRepository,
                       JwtEncoder jwtEncoder, @Value("${app.jwt.expiration-minutes}") long minutes) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.jwtEncoder = jwtEncoder;
        this.tokenDuration = Duration.ofMinutes(minutes);
    }

    /** Vérifie l'email et le mot de passe, puis délivre un jeton signé. */
    public LoginResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        try {
            authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(email, request.password()));
        } catch (BadCredentialsException e) {
            // Même message si l'email n'existe pas, pour ne pas révéler les comptes
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email ou mot de passe incorrect");
        } catch (DisabledException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Ce compte est désactivé");
        }

        AppUser user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Compte introuvable"));
        Instant now = Instant.now();
        Instant expiresAt = now.plus(tokenDuration);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                // L'identifiant ne change jamais, contrairement à l'email
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new LoginResponse(token, expiresAt, UserDto.from(user));
    }

    public UserDto profile(String email) {
        return userRepository.findByEmail(email).map(UserDto::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Compte introuvable"));
    }
}
