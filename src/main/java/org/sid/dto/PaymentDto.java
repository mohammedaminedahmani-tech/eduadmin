package org.sid.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.sid.entites.Enrollment;
import org.sid.entites.Payment;
import org.sid.entites.PaymentStatus;
import org.sid.entites.PaymentType;
import org.sid.entites.Student;

public record PaymentDto(Long id, LocalDate date, BigDecimal amount, PaymentType type,
                         PaymentStatus status, String rejectionReason, boolean hasFile,
                         Long enrollmentId, String studentCode, String studentName, String programId) {

    public static PaymentDto from(Payment p) {
        Enrollment enrollment = p.getEnrollment();
        Student student = enrollment.getStudent();
        return new PaymentDto(p.getId(), p.getDate(), p.getAmount(), p.getType(), p.getStatus(),
                p.getRejectionReason(), p.getFile() != null, enrollment.getId(), student.getCode(),
                student.getFirstName() + " " + student.getLastName(),
                enrollment.getProgram().getCode());
    }
}
