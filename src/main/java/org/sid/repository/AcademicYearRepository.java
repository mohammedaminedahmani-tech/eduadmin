package org.sid.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.sid.entites.AcademicYear;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AcademicYearRepository extends JpaRepository<AcademicYear, Long> {

    List<AcademicYear> findAllByOrderByStartDateDesc();

    boolean existsByLabel(String label);

    /** Année en cours : la dernière déjà commencée à cette date. */
    Optional<AcademicYear> findFirstByStartDateLessThanEqualOrderByStartDateDesc(LocalDate date);
}
