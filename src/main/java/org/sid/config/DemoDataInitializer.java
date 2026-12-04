package org.sid.config;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.sid.entites.AcademicYear;
import org.sid.entites.AppUser;
import org.sid.entites.AuditAction;
import org.sid.entites.AuditLog;
import org.sid.entites.Enrollment;
import org.sid.entites.EnrollmentStatus;
import org.sid.entites.Notification;
import org.sid.entites.Payment;
import org.sid.entites.PaymentStatus;
import org.sid.entites.PaymentType;
import org.sid.entites.Program;
import org.sid.entites.Role;
import org.sid.entites.Student;
import org.sid.repository.AcademicYearRepository;
import org.sid.repository.AppUserRepository;
import org.sid.repository.AuditLogRepository;
import org.sid.repository.EnrollmentRepository;
import org.sid.repository.NotificationRepository;
import org.sid.repository.PaymentRepository;
import org.sid.repository.ProgramRepository;
import org.sid.repository.StudentRepository;
import org.sid.service.FileStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

/**
 * Insère un jeu de données de démonstration couvrant tous les rôles et tous les statuts.
 * Ne fait rien si la base contient déjà des comptes.
 */
@Component
@ConditionalOnProperty("app.demo-data.enabled")
@RequiredArgsConstructor
public class DemoDataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataInitializer.class);
    private static final String EMAIL_DOMAIN = "@eduadmin.test";

    private final ProgramRepository programRepository;
    private final AcademicYearRepository academicYearRepository;
    private final StudentRepository studentRepository;
    private final AppUserRepository userRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final PaymentRepository paymentRepository;
    private final NotificationRepository notificationRepository;
    private final AuditLogRepository auditLogRepository;
    private final FileStorageService fileStorageService;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.demo-data.password}")
    private String demoPassword;

    private AppUser scolarite;
    private AppUser comptable;

    @Override
    @Transactional
    public void run(String... args) throws IOException {
        if (userRepository.count() > 0) {
            log.info("Données déjà présentes, pas d'initialisation.");
            return;
        }

        // ----- Comptes du personnel -----
        user("admin", "Rachid Amrani", Role.ADMIN, true, null);
        scolarite = user("scolarite", "Latifa Zahiri", Role.SCOLARITE, true, null);
        comptable = user("comptable", "Hassan Filali", Role.COMPTABLE, true, null);
        user("ancien.agent", "Driss Naciri", Role.SCOLARITE, false, null); // compte désactivé

        // ----- Années et filières -----
        AcademicYear lastYear = year(2025, false);
        AcademicYear currentYear = year(2026, true);

        Program glsid = program("GLSID", "Génie logiciel et systèmes informatiques distribués", 30, 18000);
        Program bdcc = program("BDCC", "Big data et cloud computing", 25, 20000);
        // Capacité volontairement atteinte, pour démontrer le refus « filière complète »
        Program sdia = program("SDIA", "Sciences des données et intelligence artificielle", 2, 22000);

        // ----- Étudiants (et leur compte) -----
        Student mohamed = student("112233", "Mohamed", "Alami", LocalDate.of(2003, 4, 12), glsid);
        Student imane = student("112244", "Imane", "Bennani", LocalDate.of(2004, 1, 25), glsid);
        Student yassine = student("112255", "Yassine", "Tazi", LocalDate.of(2003, 9, 3), bdcc);
        Student salma = student("112266", "Salma", "Idrissi", LocalDate.of(2004, 6, 17), bdcc);
        Student omar = student("112277", "Omar", "Chraibi", LocalDate.of(2003, 11, 30), sdia);
        Student hajar = student("112288", "Hajar", "Mansouri", LocalDate.of(2004, 2, 8), sdia);
        Student karim = student("112299", "Karim", "Fassi", LocalDate.of(2005, 5, 21), null);
        Student nadia = student("112300", "Nadia", "Berrada", LocalDate.of(2004, 8, 14), null);
        Student anas = student("112311", "Anas", "Kettani", LocalDate.of(2005, 3, 2), null);
        Student sara = student("112322", "Sara", "Lahlou", LocalDate.of(2004, 10, 19), glsid);
        Student mehdi = student("112333", "Mehdi", "Ouazzani", LocalDate.of(2003, 7, 6), glsid);
        student("112344", "Lina", "Sebti", LocalDate.of(2005, 12, 11), null); // sans inscription

        // ----- Année précédente : dossiers soldés -----
        Enrollment e = approved(mohamed, glsid, lastYear, LocalDate.of(2025, 9, 8), EnrollmentStatus.PAID);
        payment(e, LocalDate.of(2025, 9, 20), 9000, PaymentType.TRANSFER, PaymentStatus.VALIDATED, null);
        payment(e, LocalDate.of(2026, 1, 15), 9000, PaymentType.TRANSFER, PaymentStatus.VALIDATED, null);

        e = approved(yassine, bdcc, lastYear, LocalDate.of(2025, 9, 10), EnrollmentStatus.PAID);
        payment(e, LocalDate.of(2025, 9, 25), 20000, PaymentType.CHECK, PaymentStatus.VALIDATED, null);

        // ----- Année en cours -----
        // Valider le second paiement de Mohamed solde son dossier
        e = approved(mohamed, glsid, currentYear, LocalDate.of(2026, 9, 3), EnrollmentStatus.APPROVED);
        payment(e, LocalDate.of(2026, 9, 18), 9000, PaymentType.TRANSFER, PaymentStatus.VALIDATED, null);
        payment(e, LocalDate.of(2026, 12, 1), 9000, PaymentType.TRANSFER, PaymentStatus.CREATED, null);

        e = approved(imane, glsid, currentYear, LocalDate.of(2026, 9, 4), EnrollmentStatus.PAID);
        payment(e, LocalDate.of(2026, 9, 15), 18000, PaymentType.CHECK, PaymentStatus.VALIDATED, null);

        e = approved(yassine, bdcc, currentYear, LocalDate.of(2026, 9, 7), EnrollmentStatus.APPROVED);
        payment(e, LocalDate.of(2026, 10, 5), 5000, PaymentType.DEPOSIT, PaymentStatus.VALIDATED, null);
        payment(e, LocalDate.of(2026, 11, 30), 5000, PaymentType.DEPOSIT, PaymentStatus.CREATED, null);

        approved(salma, bdcc, currentYear, LocalDate.of(2026, 9, 9), EnrollmentStatus.APPROVED);

        e = approved(omar, sdia, currentYear, LocalDate.of(2026, 9, 2), EnrollmentStatus.APPROVED);
        payment(e, LocalDate.of(2026, 10, 12), 11000, PaymentType.TRANSFER, PaymentStatus.VALIDATED, null);

        e = approved(hajar, sdia, currentYear, LocalDate.of(2026, 9, 2), EnrollmentStatus.PAID);
        payment(e, LocalDate.of(2026, 9, 28), 22000, PaymentType.TRANSFER, PaymentStatus.VALIDATED, null);

        e = approved(sara, glsid, currentYear, LocalDate.of(2026, 9, 14), EnrollmentStatus.APPROVED);
        payment(e, LocalDate.of(2026, 11, 10), 6000, PaymentType.CHECK, PaymentStatus.REJECTED,
                "Justificatif illisible, merci de le déposer à nouveau");
        payment(e, LocalDate.of(2026, 11, 27), 6000, PaymentType.CHECK, PaymentStatus.CREATED, null);

        e = approved(mehdi, glsid, currentYear, LocalDate.of(2026, 9, 11), EnrollmentStatus.PAID);
        payment(e, LocalDate.of(2026, 9, 22), 6000, PaymentType.CASH, PaymentStatus.VALIDATED, null);
        payment(e, LocalDate.of(2026, 10, 22), 6000, PaymentType.CASH, PaymentStatus.VALIDATED, null);
        payment(e, LocalDate.of(2026, 11, 20), 6000, PaymentType.CASH, PaymentStatus.VALIDATED, null);

        // ----- Demandes en attente ou refusée -----
        request(karim, glsid, currentYear, LocalDate.of(2026, 12, 1));
        request(nadia, sdia, currentYear, LocalDate.of(2026, 12, 2));
        rejected(anas, bdcc, currentYear, LocalDate.of(2026, 11, 16),
                "Dossier incomplet : relevé de notes manquant");

        log.info("Données de démonstration insérées : {} étudiants, {} inscriptions, {} paiements.",
                studentRepository.count(), enrollmentRepository.count(), paymentRepository.count());
    }

    // ===================== Méthodes utilitaires =====================

    private AppUser user(String login, String fullName, Role role, boolean enabled, Student student) {
        return userRepository.save(AppUser.builder()
                .email(login + EMAIL_DOMAIN)
                .password(passwordEncoder.encode(demoPassword))
                .fullName(fullName)
                .role(role)
                .enabled(enabled)
                .createdAt(LocalDateTime.of(2025, 9, 1, 9, 0))
                .student(student)
                .build());
    }

    private AcademicYear year(int startYear, boolean open) {
        return academicYearRepository.save(AcademicYear.builder()
                .label(startYear + "-" + (startYear + 1))
                .startDate(LocalDate.of(startYear, 9, 1))
                .endDate(LocalDate.of(startYear + 1, 7, 15))
                .enrollmentOpen(open)
                .build());
    }

    private Program program(String code, String name, int capacity, int fees) {
        return programRepository.save(Program.builder()
                .code(code).name(name)
                .capacity(capacity)
                .annualFees(BigDecimal.valueOf(fees))
                .build());
    }

    private Student student(String code, String firstName, String lastName,
                            LocalDate birthDate, Program program) {
        String login = (firstName + "." + lastName).toLowerCase();
        Student student = studentRepository.save(Student.builder()
                .code(code).firstName(firstName).lastName(lastName)
                .email(login + EMAIL_DOMAIN)
                .birthDate(birthDate)
                .program(program)
                .build());
        user(login, firstName + " " + lastName, Role.ETUDIANT, true, student);
        return student;
    }

    private Enrollment request(Student student, Program program, AcademicYear year, LocalDate date) {
        Enrollment enrollment = enrollmentRepository.save(Enrollment.builder()
                .student(student).program(program).academicYear(year)
                .status(EnrollmentStatus.PENDING)
                .totalFees(program.getAnnualFees())
                .requestedAt(date.atTime(10, 0))
                .build());
        audit(accountOf(student), AuditAction.ENROLLMENT_REQUESTED, enrollment, null, date.atTime(10, 0));
        notify(scolarite, "Nouvelle demande d'inscription de " + student.getFirstName() + " "
                + student.getLastName() + " en " + program.getCode(), date.atTime(10, 0),
                year.isEnrollmentOpen() && date.getMonthValue() == 12);
        return enrollment;
    }

    private Enrollment approved(Student student, Program program, AcademicYear year,
                                LocalDate date, EnrollmentStatus status) {
        Enrollment enrollment = request(student, program, year, date);
        LocalDateTime decidedAt = date.plusDays(2).atTime(11, 30);
        enrollment.setStatus(status);
        enrollment.setDecidedBy(scolarite);
        enrollment.setDecidedAt(decidedAt);
        audit(scolarite, AuditAction.ENROLLMENT_APPROVED, enrollment, null, decidedAt);
        notify(accountOf(student), "Votre inscription en " + program.getCode() + " ("
                + year.getLabel() + ") est acceptée", decidedAt, false);
        return enrollment;
    }

    private void rejected(Student student, Program program, AcademicYear year,
                          LocalDate date, String reason) {
        Enrollment enrollment = request(student, program, year, date);
        LocalDateTime decidedAt = date.plusDays(2).atTime(11, 30);
        enrollment.setStatus(EnrollmentStatus.REJECTED);
        enrollment.setDecidedBy(scolarite);
        enrollment.setDecidedAt(decidedAt);
        enrollment.setRejectionReason(reason);
        audit(scolarite, AuditAction.ENROLLMENT_REJECTED, enrollment, reason, decidedAt);
        notify(accountOf(student), "Votre inscription en " + program.getCode()
                + " est refusée : " + reason, decidedAt, true);
    }

    private void payment(Enrollment enrollment, LocalDate date, int amount, PaymentType type,
                         PaymentStatus status, String rejectionReason) throws IOException {
        Student student = enrollment.getStudent();
        String studentName = student.getFirstName() + " " + student.getLastName();
        boolean processed = status != PaymentStatus.CREATED;
        LocalDateTime processedAt = processed ? date.plusDays(1).atTime(15, 0) : null;

        paymentRepository.save(Payment.builder()
                .enrollment(enrollment)
                .date(date)
                .amount(BigDecimal.valueOf(amount))
                .type(type)
                .status(status)
                .file(fileStorageService.savePdf(DemoPdf.create("Justificatif de paiement",
                        studentName + " - " + amount + " MAD - " + date)))
                .processedBy(processed ? comptable : null)
                .processedAt(processedAt)
                .rejectionReason(rejectionReason)
                .build());

        String label = "Paiement de " + amount + " MAD";
        audit(accountOf(student), AuditAction.PAYMENT_SUBMITTED, enrollment, label, date.atTime(14, 0));
        notify(comptable, label + " déposé par " + studentName, date.atTime(14, 0), !processed);

        if (status == PaymentStatus.VALIDATED) {
            audit(comptable, AuditAction.PAYMENT_VALIDATED, enrollment, label, processedAt);
            notify(accountOf(student), label + " validé", processedAt, false);
            if (enrollment.getStatus() == EnrollmentStatus.PAID && isFullyPaid(enrollment)) {
                audit(comptable, AuditAction.ENROLLMENT_PAID, enrollment, "Frais entièrement réglés", processedAt);
            }
        } else if (status == PaymentStatus.REJECTED) {
            audit(comptable, AuditAction.PAYMENT_REJECTED, enrollment, label + " : " + rejectionReason, processedAt);
            notify(accountOf(student), label + " rejeté : " + rejectionReason, processedAt, true);
        }
    }

    private boolean isFullyPaid(Enrollment enrollment) {
        return paymentRepository.sumByEnrollment(enrollment.getId(), List.of(PaymentStatus.VALIDATED))
                .compareTo(enrollment.getTotalFees()) >= 0;
    }

    private AppUser accountOf(Student student) {
        return userRepository.findByEmail(student.getEmail()).orElseThrow();
    }

    private void audit(AppUser author, AuditAction action, Enrollment enrollment,
                       String details, LocalDateTime date) {
        auditLogRepository.save(AuditLog.builder()
                .author(author).action(action).enrollment(enrollment)
                .details(details).createdAt(date)
                .build());
    }

    private void notify(AppUser recipient, String message, LocalDateTime date, boolean unread) {
        notificationRepository.save(Notification.builder()
                .recipient(recipient).message(message).createdAt(date).read(!unread)
                .build());
    }
}
