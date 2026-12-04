package org.sid.repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.sid.entites.Enrollment;
import org.sid.entites.EnrollmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    @EntityGraph(attributePaths = {"student", "program", "academicYear", "decidedBy"})
    @Query("""
            select e from Enrollment e
            where (lower(e.student.code) like :search or lower(e.student.firstName) like :search
                   or lower(e.student.lastName) like :search)
              and (:studentCode is null or e.student.code = :studentCode)
              and (:status is null or e.status = :status)
              and (:programCode is null or e.program.code = :programCode)
              and (:yearId is null or e.academicYear.id = :yearId)
              and (:from is null or e.requestedAt >= :from)
              and (:before is null or e.requestedAt < :before)
            """)
    Page<Enrollment> search(String search, String studentCode, EnrollmentStatus status, String programCode,
                            Long yearId, LocalDateTime from, LocalDateTime before, Pageable pageable);

    @Query("select e.student.code from Enrollment e where e.id = :id")
    Optional<String> findStudentCodeById(Long id);

    /** Verrouille le dossier pendant un calcul sur ses paiements. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Enrollment e where e.id = :id")
    Optional<Enrollment> lockById(Long id);

    Optional<Enrollment> findByStudentIdAndProgramIdAndAcademicYearId(String studentId, Long programId, Long yearId);

    Optional<Enrollment> findFirstByStudentIdAndAcademicYearIdAndStatusNot(
            String studentId, Long yearId, EnrollmentStatus status);

    boolean existsByStudentId(String studentId);

    boolean existsByProgramId(Long programId);

    boolean existsByAcademicYearId(Long yearId);

    long countByProgramIdAndAcademicYearIdAndStatusIn(Long programId, Long yearId, Collection<EnrollmentStatus> statuses);

    long countByAcademicYearIdAndStatusIn(Long yearId, Collection<EnrollmentStatus> statuses);

    // ----- Statistiques -----

    @Query("""
            select e.status as status, count(e) as total from Enrollment e
            where e.academicYear.id = :yearId group by e.status
            """)
    List<StatusCount> countByStatus(Long yearId);

    @Query("""
            select e.program.code as code, count(e) as total from Enrollment e
            where e.academicYear.id = :yearId and e.status in :statuses
            group by e.program.code order by e.program.code
            """)
    List<ProgramCount> countByProgram(Long yearId, Collection<EnrollmentStatus> statuses);

    @Query("""
            select coalesce(sum(e.totalFees), 0) from Enrollment e
            where e.academicYear.id = :yearId and e.status in :statuses
            """)
    BigDecimal sumFees(Long yearId, Collection<EnrollmentStatus> statuses);

    interface StatusCount {
        EnrollmentStatus getStatus();
        Long getTotal();
    }

    interface ProgramCount {
        String getCode();
        Long getTotal();
    }
}
