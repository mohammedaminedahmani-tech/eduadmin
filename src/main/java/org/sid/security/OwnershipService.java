package org.sid.security;

import org.sid.repository.AppUserRepository;
import org.sid.repository.EnrollmentRepository;
import org.sid.repository.PaymentRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

/**
 * Répond à la question « ce dossier appartient-il à l'étudiant connecté ? ».
 * Utilisé dans les contrôleurs : @PreAuthorize("@ownership.student(#code, authentication)").
 */
@Service("ownership")
@RequiredArgsConstructor
public class OwnershipService {

    private final AppUserRepository userRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final PaymentRepository paymentRepository;

    public boolean student(String code, Authentication authentication) {
        return userRepository.existsByEmailAndStudentCode(authentication.getName(), code);
    }

    public boolean enrollment(Long id, Authentication authentication) {
        return enrollmentRepository.findStudentCodeById(id)
                .filter(code -> student(code, authentication)).isPresent();
    }

    public boolean payment(Long id, Authentication authentication) {
        return paymentRepository.findStudentCodeById(id)
                .filter(code -> student(code, authentication)).isPresent();
    }
}
