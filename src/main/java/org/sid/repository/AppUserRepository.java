package org.sid.repository;

import java.util.Optional;

import org.sid.entites.AppUser;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    @EntityGraph(attributePaths = "student")
    Optional<AppUser> findByEmail(String email);

    boolean existsByEmailAndStudentCode(String email, String studentCode);
}
