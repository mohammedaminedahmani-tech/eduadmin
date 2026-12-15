package org.sid.dto;

import java.time.LocalDate;

import org.sid.entites.Student;

public record StudentDto(String id, String code, String firstName, String lastName,
                         String email, String phone, LocalDate birthDate, String programCode) {

    public static StudentDto from(Student s) {
        return new StudentDto(s.getId(), s.getCode(), s.getFirstName(), s.getLastName(),
                s.getEmail(), s.getPhone(), s.getBirthDate(),
                s.getProgram() == null ? null : s.getProgram().getCode());
    }
}
