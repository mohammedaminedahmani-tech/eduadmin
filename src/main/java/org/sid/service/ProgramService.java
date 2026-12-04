package org.sid.service;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import org.sid.dto.PageQuery;
import org.sid.dto.PageResponse;
import org.sid.dto.ProgramDto;
import org.sid.dto.ProgramRequest;
import org.sid.entites.AcademicYear;
import org.sid.entites.EnrollmentStatus;
import org.sid.entites.Program;
import org.sid.exception.BusinessException;
import org.sid.exception.NotFoundException;
import org.sid.repository.EnrollmentRepository;
import org.sid.repository.ProgramRepository;
import org.sid.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ProgramService {

    private static final Map<String, String> SORT_COLUMNS = Map.of(
            "code", "code", "name", "name", "capacity", "capacity", "annualFees", "annualFees");

    private final ProgramRepository programRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final AcademicYearService yearService;

    public PageResponse<ProgramDto> search(String search, Boolean active, PageQuery query) {
        Map<String, Long> enrolled = new HashMap<>();
        yearService.current().ifPresent(year ->
                enrollmentRepository.countByProgram(year.getId(), EnrollmentStatus.ACCEPTED)
                        .forEach(c -> enrolled.put(c.getCode(), c.getTotal())));
        return PageResponse.of(programRepository.search(PageQuery.like(search), active,
                        query.toPageable(SORT_COLUMNS, "code,asc")),
                p -> ProgramDto.from(p, enrolled.getOrDefault(p.getCode(), 0L)));
    }

    public ProgramDto findById(Long id) {
        return toDto(get(id));
    }

    @Transactional
    public ProgramDto create(ProgramRequest request) {
        Program program = new Program();
        fill(program, request);
        return ProgramDto.from(programRepository.save(program), 0);
    }

    @Transactional
    public ProgramDto update(Long id, ProgramRequest request) {
        Program program = programRepository.lockById(id).orElseThrow(ProgramService::notFound);
        long enrolled = enrolledCount(program);
        if (request.capacity() < enrolled) {
            throw new BusinessException("La capacité ne peut pas être inférieure aux "
                    + enrolled + " inscriptions déjà acceptées");
        }
        fill(program, request);
        return ProgramDto.from(program, enrolled);
    }

    @Transactional
    public void delete(Long id) {
        Program program = get(id);
        if (enrollmentRepository.existsByProgramId(id) || studentRepository.existsByProgramId(id)) {
            throw new BusinessException("Impossible de supprimer cette filière : elle a des inscriptions. "
                    + "Vous pouvez la désactiver.");
        }
        programRepository.delete(program);
    }

    private void fill(Program program, ProgramRequest request) {
        String code = request.code().toUpperCase(Locale.ROOT);
        if (!code.equals(program.getCode()) && programRepository.existsByCode(code)) {
            throw new BusinessException("Une filière existe déjà avec le code " + code);
        }
        program.setCode(code);
        program.setName(request.name().trim());
        program.setDescription(request.description());
        program.setCapacity(request.capacity());
        program.setAnnualFees(request.annualFees());
        program.setActive(request.active());
    }

    private ProgramDto toDto(Program program) {
        return ProgramDto.from(program, enrolledCount(program));
    }

    private long enrolledCount(Program program) {
        return yearService.current().map(AcademicYear::getId)
                .map(yearId -> enrollmentRepository.countByProgramIdAndAcademicYearIdAndStatusIn(
                        program.getId(), yearId, EnrollmentStatus.ACCEPTED))
                .orElse(0L);
    }

    private Program get(Long id) {
        return programRepository.findById(id).orElseThrow(ProgramService::notFound);
    }

    private static NotFoundException notFound() {
        return new NotFoundException("Filière introuvable");
    }
}
