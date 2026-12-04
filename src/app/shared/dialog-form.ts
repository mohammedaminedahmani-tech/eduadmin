import { ComponentType } from '@angular/cdk/portal';
import { signal } from '@angular/core';
import { FormGroup } from '@angular/forms';
import { MatDialog, MatDialogRef } from '@angular/material/dialog';
import { Observable, filter } from 'rxjs';
import { errorMessage, fieldErrors } from '../core/http-utils';

/** Enregistrement commun aux fenêtres de formulaire. La fenêtre se ferme si tout va bien. */
export class DialogForm<T> {
  readonly saving = signal(false);
  readonly error = signal<string | null>(null);

  constructor(
    private readonly form: FormGroup,
    private readonly ref: MatDialogRef<unknown, T>,
  ) {}

  save(request: () => Observable<T>): void {
    if (this.form.invalid || this.saving()) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    // Un clic à côté ne doit pas fermer la fenêtre pendant l'envoi
    this.ref.disableClose = true;
    this.error.set(null);
    request().subscribe({
      next: (saved) => this.ref.close(saved),
      error: (error) => {
        this.release();
        const details = Object.values(fieldErrors(error));
        this.error.set(details.length ? details.join(' · ') : errorMessage(error));
      },
      // Session expirée : l'intercepteur termine la requête sans réponse
      complete: () => this.release(),
    });
  }

  private release(): void {
    this.saving.set(false);
    this.ref.disableClose = false;
  }
}

/**
 * Ouvre une fenêtre de formulaire. N'émet que si l'utilisateur a enregistré :
 * « Annuler » ferme avec un texte vide, un clic à côté avec undefined.
 */
export function openForm<T>(
  dialog: MatDialog,
  component: ComponentType<unknown>,
  data?: unknown,
): Observable<T> {
  return dialog
    .open<unknown, unknown, T | '' | undefined>(component, { data, width: '640px' })
    .afterClosed()
    .pipe(filter((saved): saved is T => !!saved));
}
