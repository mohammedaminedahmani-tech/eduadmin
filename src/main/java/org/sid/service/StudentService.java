package org.sid.service;

import java.util.Locale;
import java.util.Map;

import org.sid.dto.PageQuery;
import org.sid.dto.PageResponse;
import org.sid.dto.StudentDto;
import org.sid.dto.StudentRequest;
import org.sid.entites.Student;
import org.sid.exception.BusinessException;
import org.sid.exception.NotFoundException;
import org.sid.repository.AppUserRepository;
import org.sid.repository.EnrollmentRepository;
import org.sid.repository.NotificationRepository;
import org.sid.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class StudentService {

    private static final Map<String, String> SORT_COLUMNS = Map.of(
            "code", "code", "firstName", "firstName", "lastName", "lastName",
            "email", "email", "programCode", "program.code");

    private final StudentRepository studentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AppUserRepository userRepository;
    private final NotificationRepository notificationRepository;

    public PageResponse<StudentDto> search(String search, String programCode, PageQuery query) {
        return PageResponse.of(studentRepository.search(PageQuery.like(search), programCode,
                query.toPageable(SORT_COLUMNS, "lastName,asc")), StudentDto::from);
    }

    public StudentDto findByCode(String code) {
        return StudentDto.from(getByCode(code));
    }

    @Transactional
    public StudentDto create(StudentRequest request) {
        Student student = new Student();
        fill(student, request);
        return StudentDto.from(studentRepository.save(student));
    }

    @Transactional
    public StudentDto update(String code, StudentRequest request) {
        Student student = getByCode(code);
        fill(student, request);
        // Le nom du compte de connexion suit celui de la fiche (120 caractères en base)
        String name = student.getFirstName() + " " + student.getLastName();
        userRepository.findByStudentId(student.getId())
                .ifPresent(user -> user.setFullName(name.substring(0, Math.min(name.length(), 120))));
        return StudentDto.from(student);
    }

    /** Suppression possible seulement sans inscription ; le compte de connexion est supprimé avec l'étudiant. */
    @Transactional
    public void delete(String code) {
        Student student = getByCode(code);
        if (enrollmentRepository.existsByStudentId(student.getId())) {
            throw new BusinessException("Impossible de supprimer cet étudiant : il possède des inscriptions");
        }
        userRepository.findByStudentId(student.getId()).ifPresent(user -> {
            notificationRepository.deleteForUser(user.getId());
            userRepository.delete(user);
            userRepository.flush();
        });
        studentRepository.delete(student);
    }

    private void fill(Student student, StudentRequest request) {
        String email = request.email().toLowerCase(Locale.ROOT);
        if (!request.code().equalsIgnoreCase(student.getCode()) && studentRepository.existsByCode(request.code())) {
            throw new BusinessException("Un étudiant existe déjà avec le code " + request.code());
        }
        if (!email.equalsIgnoreCase(student.getEmail()) && studentRepository.existsByEmail(email)) {
            throw new BusinessException("Un étudiant existe déjà avec l'email " + email);
        }
        student.setCode(request.code());
        student.setFirstName(request.firstName().trim());
        student.setLastName(request.lastName().trim());
        student.setEmail(email);
        student.setPhone(request.phone() == null || request.phone().isBlank() ? null : request.phone().trim());
        student.setBirthDate(request.birthDate());
    }

    private Student getByCode(String code) {
        return studentRepository.findByCode(code)
                .orElseThrow(() -> new NotFoundException("Étudiant introuvable : " + code));
    }
}
