import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Role, Student } from '../../core/models';
import { fakeSession } from '../../core/testing';
import { Students } from './students';

const SARA: Student = {
  id: 'x',
  code: '112322',
  firstName: 'Sara',
  lastName: 'Lahlou',
  email: null,
  phone: null,
  birthDate: null,
  programCode: 'GLSID',
};

describe('Page Étudiants', () => {
  let fixture: ComponentFixture<Students>;
  let http: HttpTestingController;

  async function open(role: Role): Promise<void> {
    sessionStorage.setItem('eduadmin.session', JSON.stringify(fakeSession(role)));
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(Students);
    http.expectOne((r) => r.url.endsWith('/programs')).flush(page([]));
  }

  function page<T>(content: T[]) {
    return { content, page: 0, size: 10, totalElements: content.length, totalPages: 1 };
  }

  function studentsRequest() {
    return http.expectOne((r) => r.url.endsWith('/students'));
  }

  async function text(): Promise<string> {
    await fixture.whenStable();
    return fixture.nativeElement.textContent;
  }

  it('affiche les étudiants et les actions pour la scolarité', async () => {
    await open('SCOLARITE');
    studentsRequest().flush(page([SARA]));
    expect(await text()).toContain('Lahlou');
    expect(fixture.nativeElement.querySelector('[aria-label="Modifier Sara Lahlou"]')).toBeTruthy();
  });

  it('cache les actions au comptable', async () => {
    await open('COMPTABLE');
    studentsRequest().flush(page([SARA]));
    const content = await text();
    expect(content).toContain('Lahlou');
    expect(content).not.toContain('Ajouter');
    expect(content).not.toContain('Actions');
  });

  it('affiche un message quand la recherche ne donne rien', async () => {
    await open('SCOLARITE');
    studentsRequest().flush(page([]));
    expect(await text()).toContain('Aucun étudiant ne correspond');
  });

  it("affiche l'erreur et permet de réessayer", async () => {
    await open('SCOLARITE');
    studentsRequest().error(new ProgressEvent('error'));
    expect(await text()).toContain('Le serveur est injoignable');

    const retry = [...fixture.nativeElement.querySelectorAll('button')].find((b) =>
      b.textContent.includes('Réessayer'),
    );
    retry.click();
    studentsRequest().flush(page([SARA]));
    expect(await text()).toContain('Lahlou');
  });
});
