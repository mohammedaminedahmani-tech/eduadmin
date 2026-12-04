import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { environment } from '../../environments/environment';
import { LoginResponse, Role, User } from './models';

const STORAGE_KEY = 'eduadmin.session';

/**
 * Session de l'utilisateur.
 * Le jeton est gardé dans sessionStorage : il disparaît à la fermeture de l'onglet.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly session = signal<LoginResponse | null>(readSession());

  readonly user = computed(() => this.session()?.user ?? null);
  readonly token = computed(() => this.session()?.token ?? null);

  login(email: string, password: string): Observable<LoginResponse> {
    return this.http
      .post<LoginResponse>(`${environment.apiUrl}/auth/login`, { email, password })
      .pipe(tap((session) => this.save(session)));
  }

  /** Relit le compte : l'administrateur a pu le modifier depuis la connexion. */
  refresh(): Observable<User> {
    return this.http
      .get<User>(`${environment.apiUrl}/auth/me`)
      .pipe(tap((user) => this.setUser(user)));
  }

  setUser(user: User): void {
    const session = this.session();
    if (session) {
      this.save({ ...session, user });
    }
  }

  logout(): void {
    sessionStorage.removeItem(STORAGE_KEY);
    this.session.set(null);
  }

  /** Vrai si un jeton non expiré est présent. */
  isLoggedIn(): boolean {
    const session = this.session();
    return session !== null && isValid(session);
  }

  hasRole(...roles: Role[]): boolean {
    const user = this.user();
    return user !== null && roles.includes(user.role);
  }

  private save(session: LoginResponse): void {
    sessionStorage.setItem(STORAGE_KEY, JSON.stringify(session));
    this.session.set(session);
  }
}

function isValid(session: LoginResponse): boolean {
  return new Date(session.expiresAt).getTime() > Date.now();
}

function readSession(): LoginResponse | null {
  try {
    const session = JSON.parse(sessionStorage.getItem(STORAGE_KEY) ?? 'null');
    return session && isValid(session) ? session : null;
  } catch {
    return null;
  }
}
