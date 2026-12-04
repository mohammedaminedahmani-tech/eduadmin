package org.sid.repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.sid.entites.Payment;
import org.sid.entites.PaymentStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    @Override
    @EntityGraph(attributePaths = {"enrollment.student", "enrollment.program"})
    List<Payment> findAll();

    @EntityGraph(attributePaths = {"enrollment.student", "enrollment.program"})
    List<Payment> findByEnrollmentStudentCode(String code);

    @EntityGraph(attributePaths = {"enrollment.student", "enrollment.program"})
    List<Payment> findByStatus(PaymentStatus status);

    @Query("select p.enrollment.student.code from Payment p where p.id = :id")
    Optional<String> findStudentCodeById(Long id);

    /** Total des paiements d'une inscription pour un statut donné (0 s'il n'y en a pas). */
    @Query("""
            select coalesce(sum(p.amount), 0) from Payment p
            where p.enrollment.id = :enrollmentId and p.status = :status
            """)
    BigDecimal sumByEnrollmentAndStatus(Long enrollmentId, PaymentStatus status);
}
