package org.sid.web;

import java.time.LocalDate;
import java.util.List;

import org.sid.dto.AuditLogDto;
import org.sid.dto.EnrollmentDto;
import org.sid.dto.EnrollmentRequest;
import org.sid.dto.PageQuery;
import org.sid.dto.PageResponse;
import org.sid.dto.RejectionRequest;
import org.sid.entites.EnrollmentStatus;
import org.sid.service.AuditService;
import org.sid.service.EnrollmentService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.format.annotation.DateTimeFormat;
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

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/enrollments")
@RequiredArgsConstructor
public class EnrollmentRestController {

    private final EnrollmentService enrollmentService;
    private final AuditService auditService;

    /** Toutes les inscriptions pour le personnel ; seulement les siennes pour un étudiant. */
    @GetMapping
    @PreAuthorize("hasAnyRole('SCOLARITE', 'COMPTABLE', 'ETUDIANT')")
    public PageResponse<EnrollmentDto> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String studentCode,
            @RequestParam(required = false) EnrollmentStatus status,
            @RequestParam(required = false) String programCode,
            @RequestParam(required = false) Long academicYearId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @ParameterObject PageQuery query) {
        return enrollmentService.search(search, studentCode, status, programCode, academicYearId, from, to, query);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SCOLARITE', 'COMPTABLE') or @ownership.enrollment(#id, authentication)")
    public EnrollmentDto findById(@PathVariable Long id) {
        return enrollmentService.findById(id);
    }

    @GetMapping("/{id}/history")
    @PreAuthorize("hasAnyRole('SCOLARITE', 'COMPTABLE') or @ownership.enrollment(#id, authentication)")
    public List<AuditLogDto> history(@PathVariable Long id) {
        return auditService.history(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ETUDIANT')")
    public EnrollmentDto request(@Valid @RequestBody EnrollmentRequest request) {
        return enrollmentService.request(request);
    }

    @PatchMapping("/{id}/approve")
    @PreAuthorize("hasRole('SCOLARITE')")
    public EnrollmentDto approve(@PathVariable Long id) {
        return enrollmentService.approve(id);
    }

    @PatchMapping("/{id}/reject")
    @PreAuthorize("hasRole('SCOLARITE')")
    public EnrollmentDto reject(@PathVariable Long id, @Valid @RequestBody RejectionRequest request) {
        return enrollmentService.reject(id, request.reason());
    }
}
