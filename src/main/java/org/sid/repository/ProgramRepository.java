package org.sid.repository;

import java.util.Optional;

import org.sid.entites.Program;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

public interface ProgramRepository extends JpaRepository<Program, Long> {

    @Query("""
            select p from Program p
            where (lower(p.code) like :search or lower(p.name) like :search)
              and (:active is null or p.active = :active)
            """)
    Page<Program> search(String search, Boolean active, Pageable pageable);

    boolean existsByCode(String code);

    long countByActiveTrue();

    /** Verrouille la filière : deux acceptations simultanées ne peuvent pas dépasser la capacité. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Program p where p.id = :id")
    Optional<Program> lockById(Long id);
}
