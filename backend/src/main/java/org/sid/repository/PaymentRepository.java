package org.sid.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.sid.entites.Payment;
import org.sid.entites.PaymentStatus;
import org.sid.entites.PaymentType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    @EntityGraph(attributePaths = {"enrollment.student", "enrollment.program", "enrollment.academicYear", "processedBy"})
    @Query("""
            select p from Payment p
            where (lower(p.enrollment.student.code) like :search
                   or lower(p.enrollment.student.firstName) like :search
                   or lower(p.enrollment.student.lastName) like :search)
              and (:studentCode is null or p.enrollment.student.code = :studentCode)
              and (:enrollmentId is null or p.enrollment.id = :enrollmentId)
              and (:status is null or p.status = :status)
              and (:type is null or p.type = :type)
              and (:from is null or p.date >= :from)
              and (:to is null or p.date <= :to)
            """)
    Page<Payment> search(String search, String studentCode, Long enrollmentId, PaymentStatus status,
                         PaymentType type, LocalDate from, LocalDate to, Pageable pageable);

    @Query("select p.enrollment.student.code from Payment p where p.id = :id")
    Optional<String> findStudentCodeById(Long id);

    /** Total des paiements d'une inscription pour les statuts donnés (0 s'il n'y en a pas). */
    @Query("""
            select coalesce(sum(p.amount), 0) from Payment p
            where p.enrollment.id = :enrollmentId and p.status in :statuses
            """)
    BigDecimal sumByEnrollment(Long enrollmentId, Collection<PaymentStatus> statuses);

    /** Total validé de plusieurs inscriptions en une seule requête, pour les listes. */
    @Query("""
            select p.enrollment.id as enrollmentId, sum(p.amount) as total from Payment p
            where p.enrollment.id in :enrollmentIds and p.status = :status
            group by p.enrollment.id
            """)
    List<EnrollmentTotal> sumByEnrollments(Collection<Long> enrollmentIds, PaymentStatus status);

    // ----- Statistiques -----

    long countByStatus(PaymentStatus status);

    @Query("""
            select coalesce(sum(p.amount), 0) from Payment p
            where p.enrollment.academicYear.id = :yearId and p.status = :status
            """)
    BigDecimal sumByYear(Long yearId, PaymentStatus status);

    @Query("""
            select year(p.date) as year, month(p.date) as month, sum(p.amount) as total from Payment p
            where p.enrollment.academicYear.id = :yearId and p.status = :status
            group by year(p.date), month(p.date) order by year(p.date), month(p.date)
            """)
    List<MonthTotal> sumByMonth(Long yearId, PaymentStatus status);

    interface EnrollmentTotal {
        Long getEnrollmentId();
        BigDecimal getTotal();
    }

    interface MonthTotal {
        Integer getYear();
        Integer getMonth();
        BigDecimal getTotal();
    }
}
