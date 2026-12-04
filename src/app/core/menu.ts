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
    label: 'Étudiants',
    icon: 'school',
    path: '/etudiants',
    description: 'Rechercher un étudiant et consulter sa fiche',
    roles: ['SCOLARITE', 'COMPTABLE'],
  },
];
