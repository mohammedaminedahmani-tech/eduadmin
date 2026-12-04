package org.sid.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.AccountStatusUserDetailsChecker;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

/**
 * Transforme un jeton valide en utilisateur connecté.
 * Le compte est relu en base à chaque requête : une désactivation ou un changement
 * de rôle prend effet immédiatement, sans attendre l'expiration du jeton.
 */
@Component
@RequiredArgsConstructor
public class JwtUserConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final AppUserDetailsService userDetailsService;

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        UserDetails user = userDetailsService.loadUserByUsername(jwt.getSubject());
        new AccountStatusUserDetailsChecker().check(user);
        return new JwtAuthenticationToken(jwt, user.getAuthorities(), user.getUsername());
    }
}
