import { TestBed } from '@angular/core/testing';
import { CanActivateFn, UrlTree } from '@angular/router';
import { routes } from '../app.routes';
import { MENU } from './menu';
import { Role } from './models';
import { connectAs } from './testing';

const ACCESS: Record<string, Role[]> = {
  inscriptions: ['SCOLARITE', 'COMPTABLE', 'ETUDIANT'],
  'inscriptions/:id': ['SCOLARITE', 'COMPTABLE', 'ETUDIANT'],
  paiements: ['COMPTABLE', 'ETUDIANT'],
  filieres: ['SCOLARITE', 'ETUDIANT'],
  annees: ['SCOLARITE'],
  comptes: ['ADMIN'],
  etudiants: ['SCOLARITE', 'COMPTABLE'],
};
const pages = routes.find((route) => route.children)!.children!;

describe('Droits des pages', () => {
  it.each<Role>(['ADMIN', 'SCOLARITE', 'COMPTABLE', 'ETUDIANT'])(
    'ouvre à %s ses pages, et seulement celles-là',
    (role) => {
      connectAs(role);
      for (const [path, allowed] of Object.entries(ACCESS)) {
        const guard = pages.find((page) => page.path === path)!.canActivate![0] as CanActivateFn;
        const result = TestBed.runInInjectionContext(() => guard(null!, null!));
        if (allowed.includes(role)) {
          expect(result, path).toBe(true);
        } else {
          expect((result as UrlTree).toString(), path).toBe('/acces-refuse');
        }
      }
    },
  );

  it('affiche dans le menu les pages autorisées, une seule fois par rôle', () => {
    for (const [path, allowed] of Object.entries(ACCESS)) {
      if (!path.includes(':')) {
        const roles = MENU.filter((item) => item.path === `/${path}`).flatMap((item) => item.roles);
        expect(roles.sort(), path).toEqual([...allowed].sort());
      }
    }
  });
});
