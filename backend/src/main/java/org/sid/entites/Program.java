package org.sid.entites;

import java.math.BigDecimal;

import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/** Filière proposée par l'établissement (ex : GLSID). */
@Entity
@Table(check = {
        @CheckConstraint(name = "ck_program_capacity", constraint = "capacity > 0"),
        @CheckConstraint(name = "ck_program_fees", constraint = "annual_fees >= 0")
})
@Getter @Setter @ToString
@NoArgsConstructor @AllArgsConstructor @Builder
public class Program {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 500)
    private String description;

    /** Nombre maximum d'inscriptions acceptées par année universitaire. */
    @Column(nullable = false)
    private int capacity;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal annualFees;

    /** Une filière inactive n'accepte plus de nouvelles demandes. */
    @Builder.Default
    @Column(nullable = false)
    private boolean active = true;
}
