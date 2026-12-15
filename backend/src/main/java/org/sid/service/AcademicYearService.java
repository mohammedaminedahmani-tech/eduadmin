package org.sid.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.sid.dto.AcademicYearDto;
import org.sid.dto.AcademicYearRequest;
import org.sid.entites.AcademicYear;
import org.sid.exception.BusinessException;
import org.sid.exception.InvalidInputException;
import org.sid.exception.NotFoundException;
import org.sid.repository.AcademicYearRepository;
import org.sid.repository.EnrollmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class AcademicYearService {

    private final AcademicYearRepository yearRepository;
    private final EnrollmentRepository enrollmentRepository;

    public List<AcademicYearDto> findAll() {
        return yearRepository.findAllByOrderByStartDateDesc().stream().map(AcademicYearDto::from).toList();
    }

    /** Année universitaire en cours, utilisée pour les statistiques. */
    public Optional<AcademicYear> current() {
        return yearRepository.findFirstByStartDateLessThanEqualOrderByStartDateDesc(LocalDate.now());
    }

    @Transactional
    public AcademicYearDto create(AcademicYearRequest request) {
        AcademicYear year = new AcademicYear();
        fill(year, request);
        return AcademicYearDto.from(yearRepository.save(year));
    }

    @Transactional
    public AcademicYearDto update(Long id, AcademicYearRequest request) {
        AcademicYear year = get(id);
        fill(year, request);
        return AcademicYearDto.from(year);
    }

    @Transactional
    public void delete(Long id) {
        AcademicYear year = get(id);
        if (enrollmentRepository.existsByAcademicYearId(id)) {
            throw new BusinessException("Impossible de supprimer cette année : elle contient des inscriptions");
        }
        yearRepository.delete(year);
    }

    private void fill(AcademicYear year, AcademicYearRequest request) {
        if (!request.endDate().isAfter(request.startDate())) {
            throw new InvalidInputException("La date de fin doit être après la date de début");
        }
        if (!request.label().equals(year.getLabel()) && yearRepository.existsByLabel(request.label())) {
            throw new BusinessException("L'année " + request.label() + " existe déjà");
        }
        year.setLabel(request.label());
        year.setStartDate(request.startDate());
        year.setEndDate(request.endDate());
        year.setEnrollmentOpen(request.enrollmentOpen());
    }

    private AcademicYear get(Long id) {
        return yearRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Année universitaire introuvable"));
    }
}
