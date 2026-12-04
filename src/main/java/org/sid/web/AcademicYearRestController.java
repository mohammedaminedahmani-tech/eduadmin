package org.sid.web;

import java.util.List;

import org.sid.dto.AcademicYearDto;
import org.sid.dto.AcademicYearRequest;
import org.sid.service.AcademicYearService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Années universitaires : consultables par tout utilisateur connecté, gérées par la scolarité. */
@RestController
@RequestMapping("/api/academic-years")
@RequiredArgsConstructor
public class AcademicYearRestController {

    private final AcademicYearService yearService;

    @GetMapping
    public List<AcademicYearDto> findAll() {
        return yearService.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('SCOLARITE')")
    public AcademicYearDto create(@Valid @RequestBody AcademicYearRequest request) {
        return yearService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SCOLARITE')")
    public AcademicYearDto update(@PathVariable Long id, @Valid @RequestBody AcademicYearRequest request) {
        return yearService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('SCOLARITE')")
    public void delete(@PathVariable Long id) {
        yearService.delete(id);
    }
}
