import { Routes } from '@angular/router';
import { authGuard, guestGuard, roleGuard } from './core/guards';

// loadComponent : chaque page est téléchargée seulement quand on l'ouvre
export const routes: Routes = [
  {
    path: 'login',
    title: 'Connexion · EduAdmin',
    canActivate: [guestGuard],
    loadComponent: () => import('./pages/login/login').then((m) => m.Login),
  },
  {
    path: '',
    canActivate: [authGuard],
    loadComponent: () => import('./layout/layout').then((m) => m.Layout),
    children: [
      {
        path: '',
        pathMatch: 'full',
        title: 'Accueil · EduAdmin',
        loadComponent: () => import('./pages/home/home').then((m) => m.Home),
      },
      {
        path: 'etudiants',
        title: 'Étudiants · EduAdmin',
        canActivate: [roleGuard('SCOLARITE', 'COMPTABLE')],
        loadComponent: () => import('./pages/students/students').then((m) => m.Students),
      },
      {
        path: 'inscriptions',
        title: 'Inscriptions · EduAdmin',
        canActivate: [roleGuard('SCOLARITE', 'COMPTABLE', 'ETUDIANT')],
        loadComponent: () => import('./pages/enrollments/enrollments').then((m) => m.Enrollments),
      },
      {
        path: 'inscriptions/:id',
        title: 'Dossier · EduAdmin',
        canActivate: [roleGuard('SCOLARITE', 'COMPTABLE', 'ETUDIANT')],
        loadComponent: () =>
          import('./pages/enrollments/enrollment-detail').then((m) => m.EnrollmentDetail),
      },
      {
        path: 'paiements',
        title: 'Paiements · EduAdmin',
        canActivate: [roleGuard('COMPTABLE', 'ETUDIANT')],
        loadComponent: () => import('./pages/payments/payments').then((m) => m.Payments),
      },
      {
        path: 'filieres',
        title: 'Filières · EduAdmin',
        canActivate: [roleGuard('SCOLARITE', 'ETUDIANT')],
        loadComponent: () => import('./pages/programs/programs').then((m) => m.Programs),
      },
      {
        path: 'annees',
        title: 'Années universitaires · EduAdmin',
        canActivate: [roleGuard('SCOLARITE')],
        loadComponent: () =>
          import('./pages/academic-years/academic-years').then((m) => m.AcademicYears),
      },
      {
        path: 'comptes',
        title: 'Comptes · EduAdmin',
        canActivate: [roleGuard('ADMIN')],
        loadComponent: () => import('./pages/users/users').then((m) => m.Users),
      },
      {
        path: 'acces-refuse',
        title: 'Accès refusé · EduAdmin',
        loadComponent: () => import('./pages/message/message').then((m) => m.Message),
        data: {
          icon: 'lock',
          heading: 'Accès refusé',
          text: "Votre profil ne permet pas d'ouvrir cette page.",
        },
      },
      {
        path: '**',
        title: 'Page introuvable · EduAdmin',
        loadComponent: () => import('./pages/message/message').then((m) => m.Message),
        data: {
          icon: 'search_off',
          heading: 'Page introuvable',
          text: "Cette adresse n'existe pas.",
        },
      },
    ],
  },
];
