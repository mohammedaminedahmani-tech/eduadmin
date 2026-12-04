package org.sid.repository;

import java.util.Optional;

import org.sid.entites.Enrollment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    @Query("select e.student.code from Enrollment e where e.id = :id")
    Optional<String> findStudentCodeById(Long id);
}
