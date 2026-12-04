package org.sid.web;

import org.sid.dto.PageQuery;
import org.sid.dto.PageResponse;
import org.sid.dto.ProgramDto;
import org.sid.dto.ProgramRequest;
import org.sid.service.ProgramService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Filières : consultables par tout utilisateur connecté, gérées par la scolarité. */
@RestController
@RequestMapping("/api/programs")
@RequiredArgsConstructor
public class ProgramRestController {

    private final ProgramService programService;

    @GetMapping
    public PageResponse<ProgramDto> search(@RequestParam(required = false) String search,
                                           @RequestParam(required = false) Boolean active,
                                           @ParameterObject PageQuery query) {
        return programService.search(search, active, query);
    }

    @GetMapping("/{id}")
    public ProgramDto findById(@PathVariable Long id) {
        return programService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('SCOLARITE')")
    public ProgramDto create(@Valid @RequestBody ProgramRequest request) {
        return programService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SCOLARITE')")
    public ProgramDto update(@PathVariable Long id, @Valid @RequestBody ProgramRequest request) {
        return programService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('SCOLARITE')")
    public void delete(@PathVariable Long id) {
        programService.delete(id);
    }
}
