package org.sid.web;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;

import org.sid.dto.PageQuery;
import org.sid.dto.PageResponse;
import org.sid.dto.PaymentDto;
import org.sid.dto.RejectionRequest;
import org.sid.entites.PaymentStatus;
import org.sid.entites.PaymentType;
import org.sid.service.PaymentService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentRestController {

    private final PaymentService paymentService;

    /** Tous les paiements pour le comptable ; seulement les siens pour un étudiant. */
    @GetMapping
    @PreAuthorize("hasAnyRole('COMPTABLE', 'ETUDIANT')")
    public PageResponse<PaymentDto> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String studentCode,
            @RequestParam(required = false) Long enrollmentId,
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(required = false) PaymentType type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @ParameterObject PageQuery query) {
        return paymentService.search(search, studentCode, enrollmentId, status, type, from, to, query);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('COMPTABLE') or @ownership.payment(#id, authentication)")
    public PaymentDto findById(@PathVariable Long id) {
        return paymentService.findById(id);
    }

    @GetMapping("/{id}/file")
    @PreAuthorize("hasRole('COMPTABLE') or @ownership.payment(#id, authentication)")
    public ResponseEntity<byte[]> file(@PathVariable Long id) throws IOException {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).body(paymentService.getFile(id));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@ownership.enrollment(#enrollmentId, authentication)")
    public PaymentDto submit(@RequestParam MultipartFile file,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                             @RequestParam BigDecimal amount,
                             @RequestParam PaymentType type,
                             @RequestParam Long enrollmentId) throws IOException {
        return paymentService.submit(file, date, amount, type, enrollmentId);
    }

    @PatchMapping("/{id}/validate")
    @PreAuthorize("hasRole('COMPTABLE')")
    public PaymentDto validate(@PathVariable Long id) {
        return paymentService.validate(id);
    }

    @PatchMapping("/{id}/reject")
    @PreAuthorize("hasRole('COMPTABLE')")
    public PaymentDto reject(@PathVariable Long id, @Valid @RequestBody RejectionRequest request) {
        return paymentService.reject(id, request.reason());
    }
}
