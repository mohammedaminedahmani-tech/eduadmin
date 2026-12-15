import { CurrencyPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { forkJoin } from 'rxjs';
import { errorMessage } from '../../core/http-utils';
import { AcademicYear, Enrollment, Program } from '../../core/models';
import { AcademicYearService } from '../../services/academic-year-service';
import { EnrollmentService } from '../../services/enrollment-service';
import { ProgramService } from '../../services/program-service';
import { DialogForm } from '../../shared/dialog-form';

/** Demande d'inscription d'un étudiant. */
@Component({
  selector: 'app-enrollment-dialog',
  imports: [
    CurrencyPipe,
    ReactiveFormsModule,
    MatButton,
    MatDialogModule,
    MatFormFieldModule,
    MatSelectModule,
  ],
  template: `
    <h2 mat-dialog-title>Demander une inscription</h2>
    <form [formGroup]="form" (ngSubmit)="save()">
      <mat-dialog-content>
        @if (loaded() && years().length === 0) {
          <p>Les inscriptions sont fermées pour le moment.</p>
        } @else {
          <div class="form-grid">
            <mat-form-field appearance="outline" class="wide">
              <mat-label>Année universitaire</mat-label>
              <mat-select formControlName="academicYearId">
                @for (year of years(); track year.id) {
                  <mat-option [value]="year.id">{{ year.label }}</mat-option>
                }
              </mat-select>
              <mat-error>Choisissez une année</mat-error>
            </mat-form-field>
            <mat-form-field appearance="outline" class="wide">
              <mat-label>Filière</mat-label>
              <mat-select formControlName="programId">
                @for (program of programs(); track program.id) {
                  <mat-option [value]="program.id">
                    {{ program.name }} · {{ program.annualFees | currency }}
                  </mat-option>
                }
              </mat-select>
              <mat-error>Choisissez une filière</mat-error>
            </mat-form-field>
          </div>
        }
        @if (state.error() ?? loadError(); as message) {
          <p class="form-error" role="alert">{{ message }}</p>
        }
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button matButton type="button" mat-dialog-close [disabled]="state.saving()">
          Annuler
        </button>
        <button
          matButton="filled"
          type="submit"
          [disabled]="state.saving() || years().length === 0"
        >
          Envoyer la demande
        </button>
      </mat-dialog-actions>
    </form>
  `,
})
export class EnrollmentDialog {
  private readonly service = inject(EnrollmentService);

  protected readonly form = new FormGroup({
    academicYearId: new FormControl<number | null>(null, Validators.required),
    programId: new FormControl<number | null>(null, Validators.required),
  });
  protected readonly state = new DialogForm<Enrollment>(this.form, inject(MatDialogRef));
  protected readonly years = signal<AcademicYear[]>([]);
  protected readonly programs = signal<Program[]>([]);
  protected readonly loaded = signal(false);
  protected readonly loadError = signal<string | null>(null);

  constructor() {
    forkJoin({
      years: inject(AcademicYearService).findAll(),
      programs: inject(ProgramService).search({ active: true, sort: 'name,asc', size: 100 }),
    }).subscribe({
      next: ({ years, programs }) => {
        this.years.set(years.filter((year) => year.enrollmentOpen));
        this.programs.set(programs.content);
        this.loaded.set(true);
        if (this.years().length === 1) {
          this.form.patchValue({ academicYearId: this.years()[0].id });
        }
      },
      error: (error) => this.loadError.set(errorMessage(error)),
    });
  }

  protected save(): void {
    this.state.save(() => {
      const { academicYearId, programId } = this.form.getRawValue();
      return this.service.create({ academicYearId: academicYearId!, programId: programId! });
    });
  }
}
