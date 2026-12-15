package org.sid.entites;

public enum Role {
    ADMIN,        // gère les comptes utilisateurs
    SCOLARITE,    // gère les étudiants, les filières et les inscriptions
    COMPTABLE,    // contrôle les paiements
    ETUDIANT      // consulte et alimente son propre dossier
}
