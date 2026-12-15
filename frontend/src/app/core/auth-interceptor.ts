import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { EMPTY, catchError, throwError } from 'rxjs';
import { environment } from '../../environments/environment';
import { AuthService } from './auth-service';
import { MessageService } from './message-service';

/** Ajoute le jeton à chaque requête vers l'API et gère la fin de session (401). */
export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const messages = inject(MessageService);

  const token = auth.token();
  const isApi = request.url.startsWith(environment.apiUrl);
  const isLogin = request.url.endsWith('/auth/login');
  if (!token || !isApi || isLogin) {
    return next(request);
  }

  return next(request.clone({ setHeaders: { Authorization: `Bearer ${token}` } })).pipe(
    catchError((error: HttpErrorResponse) => {
      if (error.status !== 401) {
        return throwError(() => error);
      }
      // Plusieurs requêtes peuvent échouer ensemble : on ne déconnecte qu'une fois
      if (auth.token() === token) {
        auth.logout();
        messages.error('Votre session a expiré, reconnectez-vous.');
        router.navigate(['/login'], { queryParams: { returnUrl: router.url } });
      }
      // La page va être quittée : inutile qu'elle affiche aussi l'erreur
      return EMPTY;
    }),
  );
};
