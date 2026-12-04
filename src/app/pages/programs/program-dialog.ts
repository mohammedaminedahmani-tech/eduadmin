import { Component, inject } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { MatSlideToggle } from '@angular/material/slide-toggle';
import { Program } from '../../core/models';
import { ProgramService } from '../../services/program-service';
import { DialogForm } from '../../shared/dialog-form';

/** Formulaire d'ajout ou de modification d'une filière. */
@Component({
  selector: 'app-program-dialog',
  imports: [
    ReactiveFormsModule,
    MatButton,
    MatDialogModule,
    MatFormFieldModule,
    MatInput,
    MatSlideToggle,
  ],
  templateUrl: './program-dialog.html',
})
export class ProgramDialog {
  private readonly service = inject(ProgramService);
  protected readonly program = inject<Program | undefined>(MAT_DIALOG_DATA);

  // Mêmes règles que le backend (ProgramRequest)
  protected readonly form = new FormGroup({
    code: new FormControl(this.program?.code ?? '', {
      nonNullable: true,
      validators: [Validators.required, Validators.pattern(/^[A-Za-z0-9-]{1,20}$/)],
    }),
    name: new FormControl(this.program?.name ?? '', {
      nonNullable: true,
      validators: [Validators.required, Validators.pattern(/\S/), Validators.maxLength(120)],
    }),
    capacity: new FormControl(this.program?.capacity ?? null, [
      Validators.required,
      Validators.min(1),
      Validators.pattern(/^\d+$/),
    ]),
    annualFees: new FormControl(this.program?.annualFees ?? null, [
      Validators.required,
      Validators.min(0.01),
    ]),
    description: new FormControl(this.program?.description ?? '', { nonNullable: true }),
    active: new FormControl(this.program?.active ?? true, { nonNullable: true }),
  });
  protected readonly state = new DialogForm<Program>(this.form, inject(MatDialogRef));

  protected save(): void {
    this.state.save(() => {
      const value = this.form.getRawValue();
      const request = {
        ...value,
        capacity: value.capacity!,
        annualFees: value.annualFees!,
        description: value.description || null,
      };
      return this.program
        ? this.service.update(this.program.id, request)
        : this.service.create(request);
    });
  }
}
