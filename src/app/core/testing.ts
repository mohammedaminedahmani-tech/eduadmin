import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { LoginResponse, Page, Role } from './models';

// Outils des tests, à ne pas utiliser dans l'application

export function fakeSession(role: Role, expiresInMs = 60_000): LoginResponse {
  return {
    token: 'jeton-de-test',
    expiresAt: new Date(Date.now() + expiresInMs).toISOString(),
    user: {
      id: 1,
      email: 'test@eduadmin.test',
      fullName: 'Compte Test',
      role,
      enabled: true,
      studentCode: null,
    },
  };
}

/** Connecte un utilisateur de ce rôle et remplace le serveur par un faux. */
export function connectAs(role: Role): HttpTestingController {
  sessionStorage.setItem('eduadmin.session', JSON.stringify(fakeSession(role)));
  TestBed.configureTestingModule({
    providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
  });
  return TestBed.inject(HttpTestingController);
}

export function pageOf<T>(content: T[]): Page<T> {
  return { content, page: 0, size: 10, totalElements: content.length, totalPages: 1 };
}

/** Bouton portant ce texte ou ce nom accessible (l'icône éventuelle est ignorée). */
export function findButton(root: ParentNode, label: string): HTMLButtonElement | undefined {
  return [...root.querySelectorAll('button')].find(
    (button) =>
      button.getAttribute('aria-label') === label || button.textContent.trim().endsWith(label),
  );
}

export function openedDialog(): Element {
  return document.querySelector('mat-dialog-container')!;
}

export function type(root: ParentNode, field: string, value: string): void {
  const input = root.querySelector<HTMLInputElement>(`[formcontrolname="${field}"]`)!;
  input.value = value;
  input.dispatchEvent(new Event('input'));
}

/** Choisit une option et renvoie le texte alors affiché par la liste. */
export async function choose(
  fixture: ComponentFixture<unknown>,
  root: ParentNode,
  field: string,
  option: string,
): Promise<string> {
  const select = root.querySelector<HTMLElement>(`mat-select[formcontrolname="${field}"]`)!;
  select.click();
  await fixture.whenStable();
  [...document.querySelectorAll<HTMLElement>('mat-option')]
    .find((item) => item.textContent.trim() === option)!
    .click();
  await fixture.whenStable();
  return select.textContent.trim();
}

/** Clique sur « Annuler » et attend la fin de la fermeture. */
export async function cancelDialog(): Promise<void> {
  findButton(openedDialog(), 'Annuler')!.click();
  await vi.waitFor(() => expect(openedDialog()).toBeNull());
}

export function shownMessage(): string | undefined {
  return document.querySelector('mat-snack-bar-container')?.textContent;
}
