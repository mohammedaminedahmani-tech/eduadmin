import { HttpTestingController } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Program, Role } from '../../core/models';
import {
  cancelDialog,
  connectAs,
  findButton,
  openedDialog,
  pageOf,
  shownMessage,
  type,
} from '../../core/testing';
import { AcademicYears } from '../academic-years/academic-years';
import { Programs } from './programs';

const SDIA: Program = {
  id: 3,
  code: 'SDIA',
  name: 'Intelligence artificielle',
  description: null,
  capacity: 2,
  annualFees: 22000,
  active: true,
  enrolledCount: 2,
  remainingSeats: 0,
};

describe('Filières et années', () => {
  let http: HttpTestingController;

  async function openPrograms(role: Role): Promise<ComponentFixture<Programs>> {
    http = connectAs(role);
    const fixture = TestBed.createComponent(Programs);
    http.expectOne((r) => r.url.endsWith('/programs')).flush(pageOf([SDIA]));
    await fixture.whenStable();
    return fixture;
  }

  it("se consultent sans modification pour l'étudiant", async () => {
    const page = (await openPrograms('ETUDIANT')).nativeElement;
    expect(page.textContent).toContain('Intelligence artificielle');
    expect(findButton(page, 'Ajouter')).toBeUndefined();
    expect(findButton(page, 'Supprimer Intelligence artificielle')).toBeUndefined();
  });

  it('modifie une filière, sauf si on annule', async () => {
    const fixture = await openPrograms('SCOLARITE');
    const edit = findButton(fixture.nativeElement, 'Modifier Intelligence artificielle')!;
    edit.click();
    await fixture.whenStable();
    await cancelDialog();
    http.verify();
    expect(shownMessage()).toBeUndefined();

    edit.click();
    await fixture.whenStable();
    type(openedDialog(), 'capacity', '0');
    findButton(openedDialog(), 'Enregistrer')!.click();
    await fixture.whenStable();
    http.verify(); // capacité invalide : rien n'est envoyé

    type(openedDialog(), 'capacity', '5');
    findButton(openedDialog(), 'Enregistrer')!.click();
    const request = http.expectOne((r) => r.method === 'PUT' && r.url.endsWith('/programs/3'));
    expect(request.request.body).toEqual({
      code: 'SDIA',
      name: 'Intelligence artificielle',
      description: null,
      capacity: 5,
      annualFees: 22000,
      active: true,
    });
  });

  it('explique pourquoi une filière utilisée ne peut pas être supprimée', async () => {
    const fixture = await openPrograms('SCOLARITE');
    findButton(fixture.nativeElement, 'Supprimer Intelligence artificielle')!.click();
    await fixture.whenStable();
    findButton(openedDialog(), 'Supprimer')!.click();
    const request = await vi.waitFor(() => http.expectOne((r) => r.method === 'DELETE'));
    request.flush({ message: 'Elle a des inscriptions' }, { status: 409, statusText: 'Conflict' });
    await fixture.whenStable();
    expect(shownMessage()).toContain('Elle a des inscriptions');
  });

  it("refuse une année qui finit avant d'avoir commencé", async () => {
    http = connectAs('SCOLARITE');
    const fixture = TestBed.createComponent(AcademicYears);
    http.expectOne((r) => r.url.endsWith('/academic-years')).flush([]);
    await fixture.whenStable();
    findButton(fixture.nativeElement, 'Ajouter')!.click();
    await fixture.whenStable();
    type(openedDialog(), 'label', '2027-2028');
    type(openedDialog(), 'startDate', '2027-09-01');
    type(openedDialog(), 'endDate', '2027-07-01');
    findButton(openedDialog(), 'Enregistrer')!.click();
    await fixture.whenStable();
    expect(openedDialog().textContent).toContain('La date de fin doit suivre');
    http.verify();
  });
});
