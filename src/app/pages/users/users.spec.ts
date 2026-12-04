import { HttpTestingController } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { AuthService } from '../../core/auth-service';
import { User } from '../../core/models';
import {
  cancelDialog,
  choose,
  connectAs,
  fakeSession,
  findButton,
  openedDialog,
  pageOf,
  shownMessage,
  type,
} from '../../core/testing';
import { Users } from './users';

const ADMIN = fakeSession('ADMIN').user;
const ANAS: User = {
  id: 9,
  email: 'anas@eduadmin.test',
  fullName: 'Anas Kettani',
  role: 'ETUDIANT',
  enabled: true,
  studentCode: '112311',
};

describe('Comptes', () => {
  let http: HttpTestingController;
  let fixture: ComponentFixture<Users>;

  beforeEach(async () => {
    http = connectAs('ADMIN');
    fixture = TestBed.createComponent(Users);
    flushList([ANAS, ADMIN]);
    await fixture.whenStable();
  });

  function flushList(users: User[]): void {
    http.expectOne((r) => r.method === 'GET' && r.url.endsWith('/users')).flush(pageOf(users));
  }

  async function click(root: ParentNode, label: string): Promise<void> {
    findButton(root, label)!.click();
    await fixture.whenStable();
  }

  it("transforme un étudiant en comptable et l'affiche", async () => {
    await click(fixture.nativeElement, 'Modifier le compte de Anas Kettani');
    expect(openedDialog().querySelector('[formcontrolname=studentCode]')).toBeTruthy();

    expect(await choose(fixture, openedDialog(), 'role', 'Comptable')).toBe('Comptable');
    expect(openedDialog().querySelector('[formcontrolname=studentCode]')).toBeNull();

    await click(openedDialog(), 'Enregistrer');
    const request = http.expectOne((r) => r.method === 'PUT' && r.url.endsWith('/users/9'));
    expect(request.request.body).toEqual({
      fullName: 'Anas Kettani',
      email: 'anas@eduadmin.test',
      role: 'COMPTABLE',
      password: null,
      studentCode: null,
    });
    const saved: User = { ...ANAS, role: 'COMPTABLE', studentCode: null };
    request.flush(saved);
    await vi.waitFor(() => flushList([saved, ADMIN]));
    await fixture.whenStable();
    expect(fixture.nativeElement.querySelector('tbody tr').textContent).toContain('Comptable');
  });

  it('garde le compte intact quand on annule', async () => {
    await click(fixture.nativeElement, 'Modifier le compte de Anas Kettani');
    await choose(fixture, openedDialog(), 'role', 'Comptable');
    await cancelDialog();
    http.verify();
    expect(shownMessage()).toBeUndefined();
    expect(fixture.nativeElement.querySelector('tbody tr').textContent).toContain('Étudiant');
  });

  it("ne laisse pas l'administrateur se désactiver ou changer son propre profil", async () => {
    const own = fixture.nativeElement.querySelectorAll('tbody tr')[1];
    expect(findButton(own, 'Désactiver')).toBeUndefined();
    await click(own, 'Modifier le compte de Compte Test');
    expect(openedDialog().querySelector('mat-select')!.getAttribute('aria-disabled')).toBe('true');
  });

  it("actualise le nom affiché quand l'administrateur modifie son compte", async () => {
    await click(fixture.nativeElement, 'Modifier le compte de Compte Test');
    type(openedDialog(), 'fullName', 'Nouveau Nom');
    await click(openedDialog(), 'Enregistrer');
    http.expectOne((r) => r.method === 'PUT').flush({ ...ADMIN, fullName: 'Nouveau Nom' });
    await vi.waitFor(() =>
      expect(TestBed.inject(AuthService).user()!.fullName).toBe('Nouveau Nom'),
    );
  });

  it('exige un mot de passe à la création', async () => {
    await click(fixture.nativeElement, 'Créer un compte');
    type(openedDialog(), 'fullName', 'Agent');
    type(openedDialog(), 'email', 'agent@eduadmin.test');
    await choose(fixture, openedDialog(), 'role', 'Scolarité');
    await click(openedDialog(), 'Enregistrer');
    expect(openedDialog().textContent).toContain('8 à 72 caractères');
    http.verify();
  });
});
