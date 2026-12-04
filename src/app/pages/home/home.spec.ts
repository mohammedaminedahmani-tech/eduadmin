import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { fakeSession } from '../../core/testing';
import { Home } from './home';

describe('Tableau de bord', () => {
  it('affiche les indicateurs et les raccourcis du rôle', async () => {
    sessionStorage.setItem('eduadmin.session', JSON.stringify(fakeSession('ADMIN')));
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    const fixture = TestBed.createComponent(Home);
    TestBed.inject(HttpTestingController)
      .expectOne((r) => r.url.endsWith('/dashboard'))
      .flush({
        academicYear: '2026-2027',
        indicators: [{ label: 'Comptes désactivés', value: 1, unit: null }],
        charts: [],
      });
    await fixture.whenStable();

    const text = fixture.nativeElement.textContent;
    expect(text).toContain('Comptes désactivés');
    expect(text).toContain('Année universitaire 2026-2027');
    const links = [...fixture.nativeElement.querySelectorAll('.shortcuts a')];
    expect(links.map((a) => a.getAttribute('href'))).toEqual(['/comptes']);
  });
});
