package org.sid.service;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.sid.dto.DashboardDto;
import org.sid.dto.DashboardDto.Chart;
import org.sid.dto.DashboardDto.ChartType;
import org.sid.dto.DashboardDto.Indicator;
import org.sid.dto.DashboardDto.Point;
import org.sid.entites.AcademicYear;
import org.sid.entites.AppUser;
import org.sid.entites.Enrollment;
import org.sid.entites.EnrollmentStatus;
import org.sid.entites.PaymentStatus;
import org.sid.entites.Role;
import org.sid.exception.BusinessException;
import org.sid.repository.AppUserRepository;
import org.sid.repository.EnrollmentRepository;
import org.sid.repository.PaymentRepository;
import org.sid.repository.ProgramRepository;
import org.sid.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

/** Chiffres et graphiques calculés à partir de la base, selon le rôle connecté. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class DashboardService {

    private static final String MAD = "MAD";
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMM yyyy", Locale.FRENCH);

    private final CurrentUserService currentUserService;
    private final AcademicYearService yearService;
    private final AppUserRepository userRepository;
    private final StudentRepository studentRepository;
    private final ProgramRepository programRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final PaymentRepository paymentRepository;

    public DashboardDto get() {
        AppUser user = currentUserService.get();
        AcademicYear year = yearService.current()
                .orElseThrow(() -> new BusinessException("Aucune année universitaire n'a commencé"));
        return switch (user.getRole()) {
            case ADMIN -> admin(year);
            case SCOLARITE -> scolarite(year);
            case COMPTABLE -> comptable(year);
            case ETUDIANT -> etudiant(year, user);
        };
    }

    private DashboardDto admin(AcademicYear year) {
        List<Point> byRole = userRepository.countByRole().stream()
                .map(c -> new Point(label(c.getRole()), number(c.getTotal()))).toList();
        return new DashboardDto(year.getLabel(), List.of(
                count("Comptes", userRepository.count()),
                count("Comptes actifs", userRepository.countByEnabled(true)),
                count("Comptes désactivés", userRepository.countByEnabled(false))),
                List.of(new Chart("Comptes par rôle", ChartType.DOUGHNUT, null, byRole)));
    }

    private DashboardDto scolarite(AcademicYear year) {
        Map<EnrollmentStatus, Long> byStatus = new EnumMap<>(EnrollmentStatus.class);
        enrollmentRepository.countByStatus(year.getId()).forEach(c -> byStatus.put(c.getStatus(), c.getTotal()));
        List<Point> byProgram = enrollmentRepository.countByProgram(year.getId(), EnrollmentStatus.ACCEPTED)
                .stream().map(c -> new Point(c.getCode(), number(c.getTotal()))).toList();

        return new DashboardDto(year.getLabel(), List.of(
                count("Étudiants", studentRepository.count()),
                count("Demandes en attente", byStatus.getOrDefault(EnrollmentStatus.PENDING, 0L)),
                count("Inscriptions acceptées", byStatus.getOrDefault(EnrollmentStatus.APPROVED, 0L)
                        + byStatus.getOrDefault(EnrollmentStatus.PAID, 0L)),
                count("Filières actives", programRepository.countByActiveTrue())),
                List.of(new Chart("Inscriptions acceptées par filière", ChartType.BAR, null, byProgram),
                        new Chart("Inscriptions par statut", ChartType.DOUGHNUT, null, byStatus.entrySet().stream()
                                .map(e -> new Point(label(e.getKey()), number(e.getValue()))).toList())));
    }

    private DashboardDto comptable(AcademicYear year) {
        BigDecimal expected = enrollmentRepository.sumFees(year.getId(), EnrollmentStatus.ACCEPTED);
        BigDecimal collected = paymentRepository.sumByYear(year.getId(), PaymentStatus.VALIDATED);
        List<Point> byMonth = paymentRepository.sumByMonth(year.getId(), PaymentStatus.VALIDATED).stream()
                .map(m -> new Point(YearMonth.of(m.getYear(), m.getMonth()).format(MONTH), m.getTotal())).toList();

        return new DashboardDto(year.getLabel(), List.of(
                count("Paiements à traiter", paymentRepository.countByStatus(PaymentStatus.CREATED)),
                new Indicator("Total encaissé", collected, MAD),
                new Indicator("Reste à encaisser", expected.subtract(collected), MAD),
                count("Dossiers soldés", enrollmentRepository.countByAcademicYearIdAndStatusIn(
                        year.getId(), List.of(EnrollmentStatus.PAID)))),
                List.of(new Chart("Encaissements par mois", ChartType.BAR, MAD, byMonth),
                        new Chart("Recouvrement de l'année", ChartType.DOUGHNUT, MAD, List.of(
                                new Point("Encaissé", collected),
                                new Point("Reste à encaisser", expected.subtract(collected))))));
    }

    private DashboardDto etudiant(AcademicYear year, AppUser user) {
        Enrollment enrollment = enrollmentRepository.findFirstByStudentIdAndAcademicYearIdAndStatusNot(
                user.getStudent().getId(), year.getId(), EnrollmentStatus.REJECTED).orElse(null);
        BigDecimal fees = BigDecimal.ZERO;
        BigDecimal paid = BigDecimal.ZERO;
        BigDecimal pending = BigDecimal.ZERO;
        if (enrollment != null) {
            fees = enrollment.getTotalFees();
            paid = paymentRepository.sumByEnrollment(enrollment.getId(), List.of(PaymentStatus.VALIDATED));
            pending = paymentRepository.sumByEnrollment(enrollment.getId(), List.of(PaymentStatus.CREATED));
        }
        BigDecimal remaining = fees.subtract(paid).subtract(pending);

        return new DashboardDto(year.getLabel(), List.of(
                new Indicator("Frais de l'année", fees, MAD),
                new Indicator("Payé et validé", paid, MAD),
                new Indicator("En cours de vérification", pending, MAD),
                new Indicator("Reste à payer", remaining, MAD)),
                enrollment == null ? List.of()
                        : List.of(new Chart("Mes frais d'inscription", ChartType.DOUGHNUT, MAD, List.of(
                                new Point("Payé et validé", paid),
                                new Point("En cours de vérification", pending),
                                new Point("Reste à payer", remaining)))));
    }

    private static Indicator count(String label, long value) {
        return new Indicator(label, number(value), null);
    }

    private static BigDecimal number(long value) {
        return BigDecimal.valueOf(value);
    }

    private static String label(EnrollmentStatus status) {
        return switch (status) {
            case PENDING -> "En attente";
            case APPROVED -> "Acceptée";
            case REJECTED -> "Refusée";
            case PAID -> "Soldée";
        };
    }

    private static String label(Role role) {
        return switch (role) {
            case ADMIN -> "Administrateur";
            case SCOLARITE -> "Scolarité";
            case COMPTABLE -> "Comptable";
            case ETUDIANT -> "Étudiant";
        };
    }
}
