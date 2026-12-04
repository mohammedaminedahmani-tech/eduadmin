import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { errorMessage, fieldErrors } from '../../core/http-utils';
import { Student } from '../../core/models';
import { StudentService } from '../../services/student-service';

/** Formulaire d'ajout ou de modification d'un étudiant. Renvoie l'étudiant enregistré. */
@Component({
  selector: 'app-student-dialog',
  imports: [ReactiveFormsModule, MatButton, MatDialogModule, MatFormFieldModule, MatInput],
  templateUrl: './student-dialog.html',
})
export class StudentDialog {
  private readonly service = inject(StudentService);
  private readonly ref = inject<MatDialogRef<StudentDialog, Student>>(MatDialogRef);
  protected readonly student = inject<Student | undefined>(MAT_DIALOG_DATA);

  // Mêmes règles que le backend (StudentRequest)
  protected readonly form = inject(NonNullableFormBuilder).group({
    code: [
      this.student?.code ?? '',
      [Validators.required, Validators.pattern(/^[A-Za-z0-9-]{1,20}$/)],
    ],
    firstName: [
      this.student?.firstName ?? '',
      [Validators.required, Validators.pattern(/\S/), Validators.maxLength(60)],
    ],
    lastName: [
      this.student?.lastName ?? '',
      [Validators.required, Validators.pattern(/\S/), Validators.maxLength(60)],
    ],
    email: [
      this.student?.email ?? '',
      [Validators.required, Validators.email, Validators.maxLength(120)],
    ],
    phone: [this.student?.phone ?? '', Validators.pattern(/^\+?[0-9 ]{8,19}$/)],
    birthDate: [this.student?.birthDate ?? ''],
  });
  protected readonly today = new Date().toISOString().slice(0, 10);
  protected readonly saving = signal(false);
  protected readonly error = signal<string | null>(null);

  protected save(): void {
    if (this.form.invalid || this.saving()) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.error.set(null);

    const value = this.form.getRawValue();
    const request = { ...value, phone: value.phone || null, birthDate: value.birthDate || null };
    const result = this.student
      ? this.service.update(this.student.code, request)
      : this.service.create(request);

    result.subscribe({
      next: (saved) => this.ref.close(saved),
      error: (error) => {
        this.saving.set(false);
        const details = Object.values(fieldErrors(error));
        this.error.set(details.length ? details.join(' · ') : errorMessage(error));
      },
    });
  }
}
