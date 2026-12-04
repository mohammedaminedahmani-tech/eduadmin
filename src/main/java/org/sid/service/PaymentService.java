package org.sid.service;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.NoSuchFileException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.sid.dto.PageQuery;
import org.sid.dto.PageResponse;
import org.sid.dto.PaymentDto;
import org.sid.entites.AppUser;
import org.sid.entites.AuditAction;
import org.sid.entites.Enrollment;
import org.sid.entites.EnrollmentStatus;
import org.sid.entites.Payment;
import org.sid.entites.PaymentStatus;
import org.sid.entites.PaymentType;
import org.sid.entites.Role;
import org.sid.exception.BusinessException;
import org.sid.exception.InvalidInputException;
import org.sid.exception.NotFoundException;
import org.sid.repository.EnrollmentRepository;
import org.sid.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import lombok.RequiredArgsConstructor;

/**
 * Processus de paiement : CREATED -> VALIDATED ou REJECTED.
 * Quand le total validé atteint les frais, l'inscription passe à PAID dans la même transaction.
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class PaymentService {

    private static final Map<String, String> SORT_COLUMNS = Map.of(
            "date", "date", "amount", "amount", "type", "type", "status", "status",
            "studentName", "enrollment.student.lastName");

    private final PaymentRepository paymentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final FileStorageService fileStorageService;
    private final CurrentUserService currentUserService;
    private final NotificationService notificationService;
    private final AuditService auditService;

    // ===================== Consultation =====================

    /** Un étudiant ne voit que ses paiements, quels que soient les filtres envoyés. */
    public PageResponse<PaymentDto> search(String search, String studentCode, Long enrollmentId,
                                           PaymentStatus status, PaymentType type,
                                           LocalDate from, LocalDate to, PageQuery query) {
        AppUser user = currentUserService.get();
        String visibleStudent = user.getRole() == Role.ETUDIANT ? user.getStudent().getCode() : studentCode;
        return PageResponse.of(paymentRepository.search(PageQuery.like(search), visibleStudent, enrollmentId,
                status, type, from, to, query.toPageable(SORT_COLUMNS, "date,desc")), PaymentDto::from);
    }

    public PaymentDto findById(Long id) {
        return PaymentDto.from(get(id));
    }

    public byte[] getFile(Long id) throws IOException {
        Payment payment = get(id);
        if (payment.getFile() == null) {
            throw new NotFoundException("Aucun justificatif pour ce paiement");
        }
        try {
            return fileStorageService.read(payment.getFile());
        } catch (NoSuchFileException e) {
            throw new NotFoundException("Le fichier du justificatif est introuvable sur le serveur");
        }
    }

    // ===================== Étape 3 : dépôt par l'étudiant =====================

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = IOException.class)
    public PaymentDto submit(MultipartFile file, LocalDate date, BigDecimal amount,
                             PaymentType type, Long enrollmentId) throws IOException {
        checkInput(file, date, amount);

        Enrollment enrollment = enrollmentRepository.lockById(enrollmentId)
                .orElseThrow(() -> new NotFoundException("Inscription introuvable"));
        if (enrollment.getStatus() == EnrollmentStatus.PAID) {
            throw new BusinessException("Cette inscription est déjà entièrement réglée");
        }
        if (enrollment.getStatus() != EnrollmentStatus.APPROVED) {
            throw new BusinessException("L'inscription doit être acceptée avant de déposer un paiement");
        }
        // Les paiements en attente comptent aussi, pour ne jamais dépasser les frais
        BigDecimal available = enrollment.getTotalFees().subtract(paymentRepository.sumByEnrollment(
                enrollmentId, List.of(PaymentStatus.CREATED, PaymentStatus.VALIDATED)));
        if (amount.compareTo(available) > 0) {
            throw new BusinessException("Le montant dépasse le reste à payer, paiements en attente compris ("
                    + format(available) + ")");
        }

        Payment payment = paymentRepository.save(Payment.builder()
                .date(date).amount(amount).type(type)
                .status(PaymentStatus.CREATED)
                .file(fileStorageService.savePdf(file.getBytes()))
                .enrollment(enrollment)
                .build());

        AppUser user = currentUserService.get();
        auditService.record(user, AuditAction.PAYMENT_SUBMITTED, enrollment, label(payment));
        notificationService.notifyRole(Role.COMPTABLE, label(payment) + " déposé par " + user.getFullName());
        return PaymentDto.from(payment);
    }

    // ===================== Étape 4 : décision du comptable =====================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PaymentDto validate(Long id) {
        Payment payment = getUnprocessed(id);
        Enrollment enrollment = enrollmentRepository.lockById(payment.getEnrollment().getId()).orElseThrow();

        BigDecimal total = payment.getAmount().add(
                paymentRepository.sumByEnrollment(enrollment.getId(), List.of(PaymentStatus.VALIDATED)));
        if (total.compareTo(enrollment.getTotalFees()) > 0) {
            throw new BusinessException("Ce paiement ferait dépasser les frais d'inscription");
        }

        AppUser accountant = process(payment, PaymentStatus.VALIDATED, null);
        auditService.record(accountant, AuditAction.PAYMENT_VALIDATED, enrollment, label(payment));
        notificationService.notifyStudent(enrollment.getStudent(), label(payment) + " validé");

        if (total.compareTo(enrollment.getTotalFees()) == 0) {
            enrollment.setStatus(EnrollmentStatus.PAID);
            auditService.record(accountant, AuditAction.ENROLLMENT_PAID, enrollment, "Frais entièrement réglés");
            notificationService.notifyStudent(enrollment.getStudent(), "Votre inscription en "
                    + enrollment.getProgram().getCode() + " est entièrement réglée");
        }
        return PaymentDto.from(payment);
    }

    @Transactional
    public PaymentDto reject(Long id, String reason) {
        Payment payment = getUnprocessed(id);
        Enrollment enrollment = payment.getEnrollment();
        AppUser accountant = process(payment, PaymentStatus.REJECTED, reason.trim());

        String message = label(payment) + " rejeté : " + reason.trim();
        auditService.record(accountant, AuditAction.PAYMENT_REJECTED, enrollment, message);
        notificationService.notifyStudent(enrollment.getStudent(), message);
        return PaymentDto.from(payment);
    }

    // ===================== Utilitaires =====================

    private void checkInput(MultipartFile file, LocalDate date, BigDecimal amount) throws IOException {
        if (amount.signum() <= 0 || amount.stripTrailingZeros().scale() > 2) {
            throw new InvalidInputException("Le montant doit être positif, avec deux décimales au maximum");
        }
        if (date.isAfter(LocalDate.now())) {
            throw new InvalidInputException("La date du paiement ne peut pas être dans le futur");
        }
        if (file.isEmpty()) {
            throw new InvalidInputException("Le justificatif est obligatoire");
        }
        // On vérifie le contenu : le type annoncé par le navigateur peut être faux
        byte[] content = file.getBytes();
        if (content.length < 5 || !new String(content, 0, 5, StandardCharsets.ISO_8859_1).equals("%PDF-")) {
            throw new InvalidInputException("Le justificatif doit être un fichier PDF");
        }
    }

    private AppUser process(Payment payment, PaymentStatus status, String reason) {
        AppUser accountant = currentUserService.get();
        payment.setStatus(status);
        payment.setProcessedBy(accountant);
        payment.setProcessedAt(LocalDateTime.now());
        payment.setRejectionReason(reason);
        return accountant;
    }

    private Payment getUnprocessed(Long id) {
        Payment payment = get(id);
        if (payment.getStatus() != PaymentStatus.CREATED) {
            throw new BusinessException("Ce paiement a déjà été traité");
        }
        return payment;
    }

    private Payment get(Long id) {
        return paymentRepository.findById(id).orElseThrow(() -> new NotFoundException("Paiement introuvable"));
    }

    private static String label(Payment payment) {
        return "Paiement de " + format(payment.getAmount());
    }

    private static String format(BigDecimal amount) {
        return amount.stripTrailingZeros().toPlainString() + " MAD";
    }
}
