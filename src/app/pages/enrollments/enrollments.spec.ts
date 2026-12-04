import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Enrollment, Role } from '../../core/models';
import { fakeSession } from '../../core/testing';
import { EnrollmentDetail } from './enrollment-detail';
import { Enrollments } from './enrollments';

const KARIM: Enrollment = {
  id: 7,
  studentCode: '112299',
  studentName: 'Karim Fassi',
  programCode: 'GLSID',
  programName: 'Génie logiciel',
  academicYear: '2026-2027',
  status: 'PENDING',
  totalFees: 18000,
  paidAmount: 0,
  remainingAmount: 18000,
  requestedAt: '2026-12-01T10:00:00',
  decidedAt: null,
  decidedBy: null,
  rejectionReason: null,
};

describe('Inscriptions', () => {
  let http: HttpTestingController;

  function connect(role: Role): void {
    sessionStorage.setItem('eduadmin.session', JSON.stringify(fakeSession(role)));
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    http = TestBed.inject(HttpTestingController);
  }

  function page<T>(content: T[]) {
    return { content, page: 0, size: 10, totalElements: content.length, totalPages: 1 };
  }

  async function openList(role: Role): Promise<ComponentFixture<Enrollments>> {
    connect(role);
    const fixture = TestBed.createComponent(Enrollments);
    http.expectOne((r) => r.url.endsWith('/programs')).flush(page([]));
    http.expectOne((r) => r.url.endsWith('/academic-years')).flush([]);
    http.expectOne((r) => r.url.endsWith('/enrollments')).flush(page([KARIM]));
    await fixture.whenStable();
    return fixture;
  }

  function button(root: ParentNode, label: string): HTMLButtonElement | undefined {
    return [...root.querySelectorAll('button')].find((b) => b.textContent.trim() === label);
  }

  it('laisse la scolarité décider', async () => {
    const fixture = await openList('SCOLARITE');
    expect(button(fixture.nativeElement, 'Accepter')).toBeTruthy();
  });

  it('ne propose aucune décision au comptable', async () => {
    const fixture = await openList('COMPTABLE');
    expect(fixture.nativeElement.textContent).toContain('Karim Fassi');
    expect(button(fixture.nativeElement, 'Accepter')).toBeUndefined();
  });

  it('exige un motif avant de refuser une demande', async () => {
    const fixture = await openList('SCOLARITE');
    button(fixture.nativeElement, 'Refuser')!.click();
    await fixture.whenStable();

    const dialog = document.querySelector('mat-dialog-container')!;
    const submit = button(dialog, 'Refuser')!;
    submit.click();
    await fixture.whenStable();
    expect(dialog.textContent).toContain('Le motif est obligatoire');
    http.expectNone((r) => r.url.endsWith('/reject'));

    const reason = dialog.querySelector('textarea')!;
    reason.value = 'Dossier incomplet';
    reason.dispatchEvent(new Event('input'));
    submit.click();
    // La requête part quand la fenêtre a fini de se fermer
    const request = await vi.waitFor(() =>
      http.expectOne((r) => r.url.endsWith('/enrollments/7/reject')),
    );
    expect(request.request.body).toEqual({ reason: 'Dossier incomplet' });
  });

  it("n'appelle pas les paiements pour la scolarité, qui n'y a pas accès", async () => {
    connect('SCOLARITE');
    const fixture = TestBed.createComponent(EnrollmentDetail);
    fixture.componentRef.setInput('id', '7');
    fixture.detectChanges();
    http.expectOne((r) => r.url.endsWith('/enrollments/7')).flush(KARIM);
    http
      .expectOne((r) => r.url.endsWith('/enrollments/7/history'))
      .flush([
        {
          id: 1,
          action: 'ENROLLMENT_REQUESTED',
          author: 'Karim Fassi',
          details: null,
          createdAt: '2026-12-01T10:00:00',
        },
      ]);
    http.expectNone((r) => r.url.endsWith('/payments'));
    await fixture.whenStable();
    expect(fixture.nativeElement.textContent).toContain("Demande d'inscription envoyée");
  });
});
