import { Component, inject } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { today } from '../../core/http-utils';
import { Student } from '../../core/models';
import { StudentService } from '../../services/student-service';
import { DialogForm } from '../../shared/dialog-form';

/** Formulaire d'ajout ou de modification d'un étudiant. Renvoie l'étudiant enregistré. */
@Component({
  selector: 'app-student-dialog',
  imports: [ReactiveFormsModule, MatButton, MatDialogModule, MatFormFieldModule, MatInput],
  templateUrl: './student-dialog.html',
})
export class StudentDialog {
  private readonly service = inject(StudentService);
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
  protected readonly today = today();
  protected readonly state = new DialogForm<Student>(this.form, inject(MatDialogRef));

  protected save(): void {
    this.state.save(() => {
      const value = this.form.getRawValue();
      const request = { ...value, phone: value.phone || null, birthDate: value.birthDate || null };
      return this.student
        ? this.service.update(this.student.code, request)
        : this.service.create(request);
    });
  }
}
