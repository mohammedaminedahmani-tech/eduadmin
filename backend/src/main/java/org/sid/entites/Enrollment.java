package org.sid.entites;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/** Inscription d'un étudiant dans une filière pour une année universitaire. */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(
        name = "uk_enrollment_student_program_year",
        columnNames = {"student_id", "program_id", "academic_year_id"}))
@Getter @Setter @ToString
@NoArgsConstructor @AllArgsConstructor @Builder
public class Enrollment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    @ToString.Exclude
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "program_id", nullable = false)
    @ToString.Exclude
    private Program program;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "academic_year_id", nullable = false)
    @ToString.Exclude
    private AcademicYear academicYear;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EnrollmentStatus status;

    /** Frais figés à la demande : un changement de tarif ne modifie pas les anciens dossiers. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal totalFees;

    @Column(nullable = false)
    private LocalDateTime requestedAt;

    // ----- Décision de la scolarité -----

    @ManyToOne(fetch = FetchType.LAZY)
    @ToString.Exclude
    private AppUser decidedBy;

    private LocalDateTime decidedAt;

    @Column(length = 500)
    private String rejectionReason;

    /** Verrou optimiste : empêche deux agents de traiter le même dossier en même temps. */
    @Version
    private Long version;
}
