package org.sid.security;

import java.util.Optional;

import org.sid.entites.AppUser;
import org.sid.repository.AppUserRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

/** Indique à Spring Security où trouver les comptes : dans la table app_user. */
@Service
@RequiredArgsConstructor
public class AppUserDetailsService implements UserDetailsService {

    private final AppUserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String email) {
        return toUserDetails(userRepository.findByEmail(email));
    }

    /** Compte désigné par un jeton. Un identifiant illisible est traité comme un compte inconnu. */
    public UserDetails loadUserById(String id) {
        return toUserDetails(id != null && id.matches("[0-9]{1,18}")
                ? userRepository.findById(Long.valueOf(id)) : Optional.empty());
    }

    private static UserDetails toUserDetails(Optional<AppUser> account) {
        return account
                .map(u -> User.withUsername(u.getEmail())
                        .password(u.getPassword())
                        .roles(u.getRole().name())
                        .disabled(!u.isEnabled())
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("Compte introuvable"));
    }
}
