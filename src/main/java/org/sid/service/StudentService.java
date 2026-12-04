package org.sid.service;

import java.util.List;

import org.sid.dto.StudentDto;
import org.sid.dto.StudentRequest;
import org.sid.entites.Program;
import org.sid.entites.Student;
import org.sid.repository.ProgramRepository;
import org.sid.repository.StudentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class StudentService {

    private final StudentRepository studentRepository;
    private final ProgramRepository programRepository;

    public StudentService(StudentRepository studentRepository, ProgramRepository programRepository) {
        this.studentRepository = studentRepository;
        this.programRepository = programRepository;
    }

    public List<StudentDto> findAll() {
        return studentRepository.findAll().stream().map(StudentDto::from).toList();
    }

    public List<StudentDto> findByProgram(String programCode) {
        return studentRepository.findByProgramCode(programCode).stream().map(StudentDto::from).toList();
    }

    public StudentDto findByCode(String code) {
        return studentRepository.findByCode(code).map(StudentDto::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Étudiant introuvable : " + code));
    }

    @Transactional
    public StudentDto create(StudentRequest request) {
        if (studentRepository.existsByCode(request.code())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Un étudiant existe déjà avec le code " + request.code());
        }
        Student student = Student.builder()
                .code(request.code())
                .firstName(request.firstName())
                .lastName(request.lastName())
                .program(findProgram(request.programId()))
                .build();
        return StudentDto.from(studentRepository.save(student));
    }

    private Program findProgram(String code) {
        if (code == null || code.isBlank()) {
            return null; // pas encore de filière
        }
        return programRepository.findByCode(code)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Filière inconnue : " + code));
    }
}
