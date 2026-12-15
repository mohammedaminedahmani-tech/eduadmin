import { Component, inject } from '@angular/core';
import {
  AbstractControl,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { MatSlideToggle } from '@angular/material/slide-toggle';
import { AcademicYear } from '../../core/models';
import { AcademicYearService } from '../../services/academic-year-service';
import { DialogForm } from '../../shared/dialog-form';

function endAfterStart(form: AbstractControl): ValidationErrors | null {
  const { startDate, endDate } = form.value;
  return startDate && endDate && endDate <= startDate ? { dates: true } : null;
}

/** Formulaire d'ajout ou de modification d'une année universitaire. */
@Component({
  selector: 'app-academic-year-dialog',
  imports: [
    ReactiveFormsModule,
    MatButton,
    MatDialogModule,
    MatFormFieldModule,
    MatInput,
    MatSlideToggle,
  ],
  template: `
    <h2 mat-dialog-title>{{ year ? 'Modifier une année' : 'Ajouter une année' }}</h2>
    <form [formGroup]="form" (ngSubmit)="save()">
      <mat-dialog-content>
        <div class="form-grid">
          <mat-form-field appearance="outline" class="wide">
            <mat-label>Année universitaire</mat-label>
            <input matInput formControlName="label" placeholder="2026-2027" />
            <mat-error>Format attendu : 2026-2027</mat-error>
          </mat-form-field>
          <mat-form-field appearance="outline" floatLabel="always">
            <mat-label>Date de début</mat-label>
            <input matInput type="date" formControlName="startDate" />
            <mat-error>Obligatoire</mat-error>
          </mat-form-field>
          <mat-form-field appearance="outline" floatLabel="always">
            <mat-label>Date de fin</mat-label>
            <input matInput type="date" formControlName="endDate" />
            <mat-error>Obligatoire</mat-error>
          </mat-form-field>
          <mat-slide-toggle class="wide" formControlName="enrollmentOpen">
            Inscriptions ouvertes
          </mat-slide-toggle>
        </div>
        @if (form.hasError('dates')) {
          <p class="form-error" role="alert">La date de fin doit suivre la date de début.</p>
        }
        @if (state.error(); as message) {
          <p class="form-error" role="alert">{{ message }}</p>
        }
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button matButton type="button" mat-dialog-close [disabled]="state.saving()">
          Annuler
        </button>
        <button matButton="filled" type="submit" [disabled]="state.saving()">Enregistrer</button>
      </mat-dialog-actions>
    </form>
  `,
})
export class AcademicYearDialog {
  private readonly service = inject(AcademicYearService);
  protected readonly year = inject<AcademicYear | undefined>(MAT_DIALOG_DATA);

  protected readonly form = inject(NonNullableFormBuilder).group(
    {
      label: [this.year?.label ?? '', [Validators.required, Validators.pattern(/^\d{4}-\d{4}$/)]],
      startDate: [this.year?.startDate ?? '', Validators.required],
      endDate: [this.year?.endDate ?? '', Validators.required],
      enrollmentOpen: this.year?.enrollmentOpen ?? false,
    },
    { validators: endAfterStart },
  );
  protected readonly state = new DialogForm<AcademicYear>(this.form, inject(MatDialogRef));

  protected save(): void {
    this.state.save(() => {
      const request = this.form.getRawValue();
      return this.year ? this.service.update(this.year.id, request) : this.service.create(request);
    });
  }
}
