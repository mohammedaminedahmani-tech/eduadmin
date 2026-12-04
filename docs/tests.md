# Bilan des tests

| Partie | Tests | Outils | Commande |
| --- | --- | --- | --- |
| Backend | 71 | JUnit 5, MockMvc, base H2 | `.\mvnw.cmd test` |
| Frontend | 37 | Vitest, Angular TestBed | `npx ng test --watch=false` |

Les tests du backend appellent l'API avec de vrais jetons et les comptes de démonstration.
Ils utilisent une base H2 en mémoire : la base MySQL n'est jamais modifiée.

## Backend

| Domaine | Ce qui est vérifié |
| --- | --- |
| Connexion | Jeton délivré, mot de passe chiffré et jamais renvoyé, même erreur pour un email inconnu et un mauvais mot de passe |
| Jeton | Refus d'un jeton absent, falsifié, expiré ou sans compte ; compte désactivé bloqué aussitôt ; session conservée après un changement d'email |
| Droits | Accès de chaque rôle à chaque ressource (200 ou 403) ; un étudiant ne lit que son dossier, ses paiements et ses justificatifs |
| Inscriptions | Demande, acceptation, refus avec motif, double décision impossible, filière complète, nouvelle demande après un refus |
| Paiements | PDF obligatoire, date et montant contrôlés, reste à payer jamais dépassé, paiement traité non modifiable, dossier soldé quand tout est payé |
| Processus complet | De la demande au dossier soldé, avec l'historique et les notifications |
| Comptes | Création, changement de rôle, email unique, un administrateur ne peut pas se bloquer lui-même |
| Filières, années, étudiants | Ajout, modification, suppression, refus de supprimer une donnée utilisée |
| Listes | Recherche, filtres, tri, pagination, résultat vide |
| Tableau de bord | Indicateurs et graphiques de chaque rôle, chiffres calculés depuis la base |

## Frontend

| Domaine | Ce qui est vérifié |
| --- | --- |
| Session | Connexion, jeton ajouté aux requêtes, déconnexion quand la session expire |
| Droits | Pages ouvertes à chaque rôle, menu cohérent avec ces droits |
| Annulation | « Annuler » n'envoie aucune requête et n'affiche aucun message |
| Formulaires | Champs obligatoires, formats, fichier PDF, dates ; rien n'est envoyé si le formulaire est invalide |
| Mise à jour | La liste affiche la nouvelle valeur après une action, y compris si un collègue a déjà traité le dossier |
| États | Chargement, erreur avec « Réessayer », liste vide |

## Vérifications manuelles

Le parcours complet a été déroulé dans un navigateur, relié à une vraie base MariaDB :

1. L'étudiante Lina Sebti demande une inscription en GLSID.
2. La scolarité accepte la demande.
3. Lina dépose un paiement de 18 000 MAD avec son justificatif PDF.
4. Le comptable ouvre le PDF et valide le paiement : le dossier passe à « Soldée ».
5. Chaque étape apparaît dans l'historique du dossier.

Les demandes simultanées (dernière place d'une filière, plusieurs dépôts ou validations en même temps)
ont aussi été essayées sur MariaDB : aucune place ni aucun paiement n'est compté deux fois.
