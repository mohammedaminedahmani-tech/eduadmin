package org.sid.dto;

import java.time.LocalDate;

import org.sid.entites.AcademicYear;

public record AcademicYearDto(Long id, String label, LocalDate startDate, LocalDate endDate,
                              boolean enrollmentOpen) {

    public static AcademicYearDto from(AcademicYear y) {
        return new AcademicYearDto(y.getId(), y.getLabel(), y.getStartDate(), y.getEndDate(), y.isEnrollmentOpen());
    }
}
