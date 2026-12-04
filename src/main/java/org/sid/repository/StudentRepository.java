package org.sid.repository;

import java.util.List;
import java.util.Optional;

import org.sid.entites.Student;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

// @EntityGraph charge la filière dans la même requête (évite le problème N+1)
public interface StudentRepository extends JpaRepository<Student, String> {

    @Override
    @EntityGraph(attributePaths = "program")
    List<Student> findAll();

    @EntityGraph(attributePaths = "program")
    Optional<Student> findByCode(String code);

    @EntityGraph(attributePaths = "program")
    List<Student> findByProgramCode(String programCode);

    boolean existsByCode(String code);
}
