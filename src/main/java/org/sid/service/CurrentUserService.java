package org.sid.service;

import org.sid.entites.AppUser;
import org.sid.exception.NotFoundException;
import org.sid.repository.AppUserRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

/** Donne le compte de l'utilisateur qui fait la requête. */
@Service
@RequiredArgsConstructor
public class CurrentUserService {

    private final AppUserRepository userRepository;

    public AppUser get() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("Compte introuvable"));
    }
}
