import { signal } from '@angular/core';
import { FormGroup } from '@angular/forms';
import { MatDialogRef } from '@angular/material/dialog';
import { Observable } from 'rxjs';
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
    this.error.set(null);
    request().subscribe({
      next: (saved) => this.ref.close(saved),
      error: (error) => {
        this.saving.set(false);
        const details = Object.values(fieldErrors(error));
        this.error.set(details.length ? details.join(' · ') : errorMessage(error));
      },
      // Session expirée : l'intercepteur termine la requête sans réponse
      complete: () => this.saving.set(false),
    });
  }
}
