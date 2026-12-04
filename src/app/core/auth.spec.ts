import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, UrlTree, provideRouter } from '@angular/router';
import { environment } from '../../environments/environment';
import { authInterceptor } from './auth-interceptor';
import { AuthService } from './auth-service';
import { roleGuard } from './guards';
import { LoginResponse } from './models';
import { fakeSession } from './testing';

const API = environment.apiUrl;

describe('Authentification', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  function login(session: LoginResponse): AuthService {
    const auth = TestBed.inject(AuthService);
    auth.login('test@eduadmin.test', 'secret').subscribe();
    http.expectOne(`${API}/auth/login`).flush(session);
    return auth;
  }

  it('garde la session après la connexion et la supprime à la déconnexion', () => {
    const auth = login(fakeSession('SCOLARITE'));
    expect(auth.isLoggedIn()).toBe(true);
    expect(auth.hasRole('SCOLARITE')).toBe(true);
    expect(auth.hasRole('ADMIN')).toBe(false);

    auth.logout();
    expect(auth.isLoggedIn()).toBe(false);
    expect(sessionStorage.length).toBe(0);
  });

  it('refuse une session expirée', () => {
    expect(login(fakeSession('ADMIN', -1000)).isLoggedIn()).toBe(false);
  });

  it("ajoute le jeton aux requêtes de l'API, mais pas aux autres sites", () => {
    login(fakeSession('SCOLARITE'));
    const client = TestBed.inject(HttpClient);
    client.get(`${API}/students`).subscribe();
    client.get('https://autre-site.test/x').subscribe();

    const api = http.expectOne(`${API}/students`);
    expect(api.request.headers.get('Authorization')).toBe('Bearer jeton-de-test');
    const other = http.expectOne('https://autre-site.test/x');
    expect(other.request.headers.has('Authorization')).toBe(false);
  });

  it('déconnecte et renvoie à la connexion quand le serveur répond 401', () => {
    const auth = login(fakeSession('SCOLARITE'));
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    TestBed.inject(HttpClient).get(`${API}/students`).subscribe();
    http.expectOne(`${API}/students`).flush(null, { status: 401, statusText: 'Unauthorized' });

    expect(auth.isLoggedIn()).toBe(false);
    expect(navigate).toHaveBeenCalledWith(['/login'], expect.anything());
  });

  it('bloque une page interdite au rôle connecté', () => {
    login(fakeSession('ETUDIANT'));
    const run = (guard: ReturnType<typeof roleGuard>) =>
      TestBed.runInInjectionContext(() => guard({} as never, {} as never));

    expect(run(roleGuard('ETUDIANT'))).toBe(true);
    expect((run(roleGuard('SCOLARITE')) as UrlTree).toString()).toBe('/acces-refuse');
  });
});
