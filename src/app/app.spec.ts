import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from './app.routes';
import { Login } from './pages/login/login';

describe('Routes', () => {
  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter(routes)],
    });
  });

  it('envoie un visiteur non connecté vers la page de connexion', async () => {
    const harness = await RouterTestingHarness.create();
    const page = await harness.navigateByUrl('/etudiants');
    expect(page).toBeInstanceOf(Login);
  });
});
