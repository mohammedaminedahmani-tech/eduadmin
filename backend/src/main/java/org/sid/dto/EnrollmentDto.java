package org.sid.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.sid.entites.Enrollment;
import org.sid.entites.EnrollmentStatus;
import org.sid.entites.Student;

/** paidAmount : somme des paiements validés. */
public record EnrollmentDto(Long id, String studentCode, String studentName, String programCode,
                            String programName, String academicYear, EnrollmentStatus status,
                            BigDecimal totalFees, BigDecimal paidAmount, BigDecimal remainingAmount,
                            LocalDateTime requestedAt, LocalDateTime decidedAt, String decidedBy,
                            String rejectionReason) {

    public static EnrollmentDto from(Enrollment e, BigDecimal paidAmount) {
        Student student = e.getStudent();
        return new EnrollmentDto(e.getId(), student.getCode(), student.getFirstName() + " " + student.getLastName(),
                e.getProgram().getCode(), e.getProgram().getName(), e.getAcademicYear().getLabel(), e.getStatus(),
                e.getTotalFees(), paidAmount, e.getTotalFees().subtract(paidAmount),
                e.getRequestedAt(), e.getDecidedAt(),
                e.getDecidedBy() == null ? null : e.getDecidedBy().getFullName(), e.getRejectionReason());
    }
}
