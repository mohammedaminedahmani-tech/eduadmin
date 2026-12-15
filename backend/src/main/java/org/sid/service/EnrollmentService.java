package org.sid.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.sid.dto.EnrollmentDto;
import org.sid.dto.EnrollmentRequest;
import org.sid.dto.PageQuery;
import org.sid.dto.PageResponse;
import org.sid.entites.AcademicYear;
import org.sid.entites.AppUser;
import org.sid.entites.AuditAction;
import org.sid.entites.Enrollment;
import org.sid.entites.EnrollmentStatus;
import org.sid.entites.PaymentStatus;
import org.sid.entites.Program;
import org.sid.entites.Role;
import org.sid.entites.Student;
import org.sid.exception.BusinessException;
import org.sid.exception.NotFoundException;
import org.sid.repository.AcademicYearRepository;
import org.sid.repository.EnrollmentRepository;
import org.sid.repository.PaymentRepository;
import org.sid.repository.ProgramRepository;
import org.sid.repository.StudentRepository;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

/**
 * Processus d'inscription : PENDING -> APPROVED ou REJECTED, puis PAID (voir PaymentService).
 *
 * Les transitions utilisent un verrou en base et l'isolation READ_COMMITTED :
 * après avoir attendu le verrou, on relit bien les données validées par l'autre utilisateur.
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class EnrollmentService {

    private static final Map<String, String> SORT_COLUMNS = Map.of(
            "requestedAt", "requestedAt", "studentName", "student.lastName", "programCode", "program.code",
            "academicYear", "academicYear.label", "status", "status", "totalFees", "totalFees");

    private final EnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final ProgramRepository programRepository;
    private final AcademicYearRepository yearRepository;
    private final PaymentRepository paymentRepository;
    private final CurrentUserService currentUserService;
    private final NotificationService notificationService;
    private final AuditService auditService;

    // ===================== Consultation =====================

    /** Un étudiant ne voit que ses inscriptions, quels que soient les filtres envoyés. */
    public PageResponse<EnrollmentDto> search(String search, String studentCode, EnrollmentStatus status,
                                              String programCode, Long yearId, LocalDate from, LocalDate to,
                                              PageQuery query) {
        AppUser user = currentUserService.get();
        String visibleStudent = user.getRole() == Role.ETUDIANT ? user.getStudent().getCode() : studentCode;

        Page<Enrollment> page = enrollmentRepository.search(PageQuery.like(search), visibleStudent, status,
                programCode, yearId,
                from == null ? null : from.atStartOfDay(),
                to == null ? null : to.plusDays(1).atStartOfDay(),
                query.toPageable(SORT_COLUMNS, "requestedAt,desc"));

        Map<Long, BigDecimal> paid = new HashMap<>();
        List<Long> ids = page.map(Enrollment::getId).getContent();
        if (!ids.isEmpty()) {
            paymentRepository.sumByEnrollments(ids, PaymentStatus.VALIDATED)
                    .forEach(t -> paid.put(t.getEnrollmentId(), t.getTotal()));
        }
        return PageResponse.of(page, e -> EnrollmentDto.from(e, paid.getOrDefault(e.getId(), BigDecimal.ZERO)));
    }

    public EnrollmentDto findById(Long id) {
        return toDto(get(id));
    }

    // ===================== Étape 1 : demande de l'étudiant =====================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EnrollmentDto request(EnrollmentRequest request) {
        AppUser user = currentUserService.get();
        Student student = studentRepository.lockById(user.getStudent().getId()).orElseThrow();
        Program program = programRepository.findById(request.programId())
                .orElseThrow(() -> new NotFoundException("Filière introuvable"));
        AcademicYear year = yearRepository.findById(request.academicYearId())
                .orElseThrow(() -> new NotFoundException("Année universitaire introuvable"));

        if (!year.isEnrollmentOpen()) {
            throw new BusinessException("Les inscriptions sont fermées pour l'année " + year.getLabel());
        }
        if (!program.isActive()) {
            throw new BusinessException("La filière " + program.getCode() + " n'accepte plus d'inscriptions");
        }
        enrollmentRepository.findFirstByStudentIdAndAcademicYearIdAndStatusNot(
                student.getId(), year.getId(), EnrollmentStatus.REJECTED).ifPresent(existing -> {
            throw new BusinessException("Vous avez déjà une inscription en "
                    + existing.getProgram().getCode() + " pour l'année " + year.getLabel());
        });

        // Après un refus, l'étudiant peut redéposer sa demande : le même dossier est réutilisé
        Enrollment enrollment = enrollmentRepository
                .findByStudentIdAndProgramIdAndAcademicYearId(student.getId(), program.getId(), year.getId())
                .orElseGet(() -> Enrollment.builder()
                        .student(student).program(program).academicYear(year).build());
        enrollment.setStatus(EnrollmentStatus.PENDING);
        enrollment.setTotalFees(program.getAnnualFees());
        enrollment.setRequestedAt(LocalDateTime.now());
        enrollment.setDecidedBy(null);
        enrollment.setDecidedAt(null);
        enrollment.setRejectionReason(null);
        enrollmentRepository.save(enrollment);

        auditService.record(user, AuditAction.ENROLLMENT_REQUESTED, enrollment, null);
        notificationService.notifyRole(Role.SCOLARITE, "Nouvelle demande d'inscription de "
                + user.getFullName() + " en " + program.getCode());
        return toDto(enrollment);
    }

    // ===================== Étape 2 : décision de la scolarité =====================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EnrollmentDto approve(Long id) {
        Enrollment enrollment = getPending(id);
        Program program = programRepository.lockById(enrollment.getProgram().getId()).orElseThrow();
        AcademicYear year = enrollment.getAcademicYear();

        long accepted = enrollmentRepository.countByProgramIdAndAcademicYearIdAndStatusIn(
                program.getId(), year.getId(), EnrollmentStatus.ACCEPTED);
        if (accepted >= program.getCapacity()) {
            throw new BusinessException("La filière " + program.getCode() + " est complète ("
                    + program.getCapacity() + " places)");
        }

        AppUser agent = decide(enrollment, EnrollmentStatus.APPROVED, null);
        enrollment.getStudent().setProgram(program);

        auditService.record(agent, AuditAction.ENROLLMENT_APPROVED, enrollment, null);
        notificationService.notifyStudent(enrollment.getStudent(), "Votre inscription en " + program.getCode()
                + " (" + year.getLabel() + ") est acceptée");
        return toDto(enrollment);
    }

    @Transactional
    public EnrollmentDto reject(Long id, String reason) {
        Enrollment enrollment = getPending(id);
        AppUser agent = decide(enrollment, EnrollmentStatus.REJECTED, reason.trim());

        auditService.record(agent, AuditAction.ENROLLMENT_REJECTED, enrollment, reason.trim());
        notificationService.notifyStudent(enrollment.getStudent(), "Votre inscription en "
                + enrollment.getProgram().getCode() + " est refusée : " + reason.trim());
        return toDto(enrollment);
    }

    // ===================== Utilitaires =====================

    private AppUser decide(Enrollment enrollment, EnrollmentStatus status, String reason) {
        AppUser agent = currentUserService.get();
        enrollment.setStatus(status);
        enrollment.setDecidedBy(agent);
        enrollment.setDecidedAt(LocalDateTime.now());
        enrollment.setRejectionReason(reason);
        return agent;
    }

    private Enrollment getPending(Long id) {
        Enrollment enrollment = enrollmentRepository.lockById(id).orElseThrow(EnrollmentService::notFound);
        if (enrollment.getStatus() != EnrollmentStatus.PENDING) {
            throw new BusinessException("Cette demande a déjà été traitée");
        }
        return enrollment;
    }

    private Enrollment get(Long id) {
        return enrollmentRepository.findById(id).orElseThrow(EnrollmentService::notFound);
    }

    private static NotFoundException notFound() {
        return new NotFoundException("Inscription introuvable");
    }

    private EnrollmentDto toDto(Enrollment enrollment) {
        return EnrollmentDto.from(enrollment,
                paymentRepository.sumByEnrollment(enrollment.getId(), List.of(PaymentStatus.VALIDATED)));
    }
}
