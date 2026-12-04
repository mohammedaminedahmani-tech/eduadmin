package org.sid.entites;

public enum EnrollmentStatus {
    PENDING,    // demande déposée, en attente de la scolarité
    APPROVED,   // acceptée, paiement attendu
    REJECTED,   // refusée avec un motif
    PAID        // totalité des frais réglée
}
