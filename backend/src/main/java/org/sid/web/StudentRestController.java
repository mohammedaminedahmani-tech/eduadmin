package org.sid.web;

import org.sid.dto.PageQuery;
import org.sid.dto.PageResponse;
import org.sid.dto.StudentDto;
import org.sid.dto.StudentRequest;
import org.sid.service.StudentService;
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

@RestController
@RequestMapping("/api/students")
@RequiredArgsConstructor
public class StudentRestController {

    private final StudentService studentService;

    @GetMapping
    @PreAuthorize("hasAnyRole('SCOLARITE', 'COMPTABLE')")
    public PageResponse<StudentDto> search(@RequestParam(required = false) String search,
                                           @RequestParam(required = false) String programCode,
                                           @ParameterObject PageQuery query) {
        return studentService.search(search, programCode, query);
    }

    @GetMapping("/{code}")
    @PreAuthorize("hasAnyRole('SCOLARITE', 'COMPTABLE') or @ownership.student(#code, authentication)")
    public StudentDto findByCode(@PathVariable String code) {
        return studentService.findByCode(code);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('SCOLARITE')")
    public StudentDto create(@Valid @RequestBody StudentRequest request) {
        return studentService.create(request);
    }

    @PutMapping("/{code}")
    @PreAuthorize("hasRole('SCOLARITE')")
    public StudentDto update(@PathVariable String code, @Valid @RequestBody StudentRequest request) {
        return studentService.update(code, request);
    }

    @DeleteMapping("/{code}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('SCOLARITE')")
    public void delete(@PathVariable String code) {
        studentService.delete(code);
    }
}
