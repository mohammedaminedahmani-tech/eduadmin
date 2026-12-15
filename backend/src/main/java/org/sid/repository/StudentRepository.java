package org.sid.repository;

import java.util.Optional;

import org.sid.entites.Student;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

// @EntityGraph charge la filière dans la même requête (évite le problème N+1)
public interface StudentRepository extends JpaRepository<Student, String> {

    @EntityGraph(attributePaths = "program")
    @Query("""
            select s from Student s left join s.program p
            where (lower(s.code) like :search or lower(s.firstName) like :search
                   or lower(s.lastName) like :search or lower(s.email) like :search)
              and (:programCode is null or p.code = :programCode)
            """)
    Page<Student> search(String search, String programCode, Pageable pageable);

    @EntityGraph(attributePaths = "program")
    Optional<Student> findByCode(String code);

    boolean existsByCode(String code);

    boolean existsByEmail(String email);

    boolean existsByProgramId(Long programId);

    /** Verrouille la ligne : deux demandes simultanées du même étudiant sont traitées l'une après l'autre. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Student s where s.id = :id")
    Optional<Student> lockById(String id);
}
