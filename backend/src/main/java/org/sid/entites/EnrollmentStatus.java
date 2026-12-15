package org.sid.entites;

import java.util.Set;

public enum EnrollmentStatus {
    PENDING,    // demande déposée, en attente de la scolarité
    APPROVED,   // acceptée, paiement attendu
    REJECTED,   // refusée avec un motif
    PAID;       // totalité des frais réglée

    /** Statuts qui occupent une place dans la filière. */
    public static final Set<EnrollmentStatus> ACCEPTED = Set.of(APPROVED, PAID);
}
