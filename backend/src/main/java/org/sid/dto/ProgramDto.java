package org.sid.dto;

import java.math.BigDecimal;

import org.sid.entites.Program;

/** enrolledCount : inscriptions acceptées pour l'année en cours. */
public record ProgramDto(Long id, String code, String name, String description, int capacity,
                         BigDecimal annualFees, boolean active, long enrolledCount, long remainingSeats) {

    public static ProgramDto from(Program p, long enrolledCount) {
        return new ProgramDto(p.getId(), p.getCode(), p.getName(), p.getDescription(), p.getCapacity(),
                p.getAnnualFees(), p.isActive(), enrolledCount, Math.max(p.getCapacity() - enrolledCount, 0));
    }
}
