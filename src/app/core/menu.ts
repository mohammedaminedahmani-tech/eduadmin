import { Role } from './models';

export interface MenuItem {
  label: string;
  icon: string;
  path: string;
  description: string;
  /** Rôles qui voient cette entrée. Doit correspondre au roleGuard de la route. */
  roles: Role[];
}

/** Entrées du menu et raccourcis de l'accueil. */
export const MENU: MenuItem[] = [
  {
    label: 'Inscriptions',
    icon: 'assignment',
    path: '/inscriptions',
    description: 'Accepter ou refuser les demandes',
    roles: ['SCOLARITE'],
  },
  {
    label: 'Inscriptions',
    icon: 'assignment',
    path: '/inscriptions',
    description: 'Consulter les dossiers et leurs montants',
    roles: ['COMPTABLE'],
  },
  {
    label: 'Mes inscriptions',
    icon: 'assignment',
    path: '/inscriptions',
    description: 'Demander une inscription et suivre le dossier',
    roles: ['ETUDIANT'],
  },
  {
    label: 'Paiements',
    icon: 'payments',
    path: '/paiements',
    description: 'Vérifier les justificatifs et valider les paiements',
    roles: ['COMPTABLE'],
  },
  {
    label: 'Mes paiements',
    icon: 'payments',
    path: '/paiements',
    description: 'Déposer un paiement et suivre sa vérification',
    roles: ['ETUDIANT'],
  },
  {
    label: 'Étudiants',
    icon: 'school',
    path: '/etudiants',
    description: 'Rechercher un étudiant et consulter sa fiche',
    roles: ['SCOLARITE', 'COMPTABLE'],
  },
  {
    label: 'Filières',
    icon: 'category',
    path: '/filieres',
    description: 'Gérer les filières, les places et les frais',
    roles: ['SCOLARITE'],
  },
  {
    label: 'Filières',
    icon: 'category',
    path: '/filieres',
    description: 'Consulter les filières, les places et les frais',
    roles: ['ETUDIANT'],
  },
  {
    label: 'Années universitaires',
    icon: 'calendar_month',
    path: '/annees',
    description: 'Ouvrir ou fermer les inscriptions',
    roles: ['SCOLARITE'],
  },
  {
    label: 'Comptes',
    icon: 'manage_accounts',
    path: '/comptes',
    description: 'Créer, modifier et désactiver les comptes',
    roles: ['ADMIN'],
  },
];
