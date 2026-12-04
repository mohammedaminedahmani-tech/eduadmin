import { Component, inject } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import {
  MAT_DIALOG_DATA,
  MatDialog,
  MatDialogModule,
  MatDialogRef,
} from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { Observable, filter } from 'rxjs';

/** Demande le motif d'un refus. L'étudiant le reçoit dans sa notification. */
@Component({
  selector: 'app-reason-dialog',
  imports: [ReactiveFormsModule, MatButton, MatDialogModule, MatFormFieldModule, MatInput],
  template: `
    <h2 mat-dialog-title>{{ title }}</h2>
    <form [formGroup]="form" (ngSubmit)="submit()">
      <mat-dialog-content>
        <p>L'étudiant recevra ce motif dans ses notifications.</p>
        <mat-form-field appearance="outline" class="wide">
          <mat-label>Motif du refus</mat-label>
          <textarea matInput rows="3" maxlength="300" formControlName="reason"></textarea>
          <mat-hint align="end">{{ reason.value.length }} / 300</mat-hint>
          <mat-error>Le motif est obligatoire</mat-error>
        </mat-form-field>
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button matButton type="button" mat-dialog-close>Annuler</button>
        <button matButton="filled" type="submit">Refuser</button>
      </mat-dialog-actions>
    </form>
  `,
})
export class ReasonDialog {
  private readonly ref = inject<MatDialogRef<ReasonDialog, string>>(MatDialogRef);
  protected readonly title = inject<string>(MAT_DIALOG_DATA);
  protected readonly reason = new FormControl('', {
    nonNullable: true,
    validators: [Validators.required, Validators.pattern(/\S/), Validators.maxLength(300)],
  });
  protected readonly form = new FormGroup({ reason: this.reason });

  protected submit(): void {
    if (this.reason.valid) {
      this.ref.close(this.reason.value.trim());
    } else {
      this.reason.markAsTouched();
    }
  }
}

/** Ouvre la fenêtre et renvoie le motif. N'émet rien si l'utilisateur annule. */
export function askReason(dialog: MatDialog, title: string): Observable<string> {
  return dialog
    .open<ReasonDialog, string, string>(ReasonDialog, { data: title, width: '480px' })
    .afterClosed()
    .pipe(filter((reason) => reason !== undefined));
}
