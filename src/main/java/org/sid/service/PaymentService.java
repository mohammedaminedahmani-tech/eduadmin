package org.sid.service;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.sid.dto.PaymentDto;
import org.sid.entites.Enrollment;
import org.sid.entites.Payment;
import org.sid.entites.PaymentStatus;
import org.sid.entites.PaymentType;
import org.sid.repository.EnrollmentRepository;
import org.sid.repository.PaymentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class PaymentService {

    private final EnrollmentRepository enrollmentRepository;
    private final PaymentRepository paymentRepository;
    private final FileStorageService fileStorageService;

    public PaymentService(EnrollmentRepository enrollmentRepository,
                          PaymentRepository paymentRepository,
                          FileStorageService fileStorageService) {
        this.enrollmentRepository = enrollmentRepository;
        this.paymentRepository = paymentRepository;
        this.fileStorageService = fileStorageService;
    }

    @Transactional(readOnly = true)
    public List<PaymentDto> findAll() {
        return paymentRepository.findAll().stream().map(PaymentDto::from).toList();
    }

    @Transactional(readOnly = true)
    public PaymentDto findById(Long id) {
        return PaymentDto.from(getPayment(id));
    }

    @Transactional(readOnly = true)
    public List<PaymentDto> findByStudent(String code) {
        return paymentRepository.findByEnrollmentStudentCode(code).stream().map(PaymentDto::from).toList();
    }

    @Transactional(readOnly = true)
    public List<PaymentDto> findByStatus(PaymentStatus status) {
        return paymentRepository.findByStatus(status).stream().map(PaymentDto::from).toList();
    }

    // 1) Créer un paiement avec son justificatif PDF
    public PaymentDto savePayment(MultipartFile file, LocalDate date, BigDecimal amount,
                                  PaymentType type, Long enrollmentId) throws IOException {

        Enrollment enrollment = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Inscription introuvable : " + enrollmentId));
        if (amount.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Le montant doit être supérieur à zéro");
        }
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Fichier manquant");
        }
        if (!"application/pdf".equals(file.getContentType())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Le justificatif doit être un fichier PDF");
        }

        Payment payment = Payment.builder()
                .date(date)
                .amount(amount)
                .type(type)
                .status(PaymentStatus.CREATED)
                .file(fileStorageService.savePdf(file.getBytes()))
                .enrollment(enrollment)
                .build();

        return PaymentDto.from(paymentRepository.save(payment));
    }

    // 2) Lire le fichier PDF d'un paiement
    @Transactional(readOnly = true)
    public byte[] getPaymentFile(Long paymentId) throws IOException {
        Payment payment = getPayment(paymentId);
        if (payment.getFile() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Aucun justificatif pour le paiement " + paymentId);
        }
        return fileStorageService.read(payment.getFile());
    }

    // 3) Modifier le statut d'un paiement (les règles de transition arrivent à l'étape 3)
    public PaymentDto updatePaymentStatus(PaymentStatus status, Long paymentId) {
        Payment payment = getPayment(paymentId);
        payment.setStatus(status);
        return PaymentDto.from(payment);
    }

    private Payment getPayment(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Paiement introuvable : " + id));
    }
}
