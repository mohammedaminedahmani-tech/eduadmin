import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth-service';
import { Role } from './models';

/** Page réservée aux utilisateurs connectés. */
export const authGuard: CanActivateFn = (_route, state) =>
  inject(AuthService).isLoggedIn() ||
  inject(Router).createUrlTree(['/login'], { queryParams: { returnUrl: state.url } });

/** Page de connexion : inutile si l'on est déjà connecté. */
export const guestGuard: CanActivateFn = () =>
  !inject(AuthService).isLoggedIn() || inject(Router).createUrlTree(['/']);

/** Page réservée à certains rôles. Le backend vérifie aussi ces droits. */
export function roleGuard(...roles: Role[]): CanActivateFn {
  return () =>
    inject(AuthService).hasRole(...roles) || inject(Router).createUrlTree(['/acces-refuse']);
}
