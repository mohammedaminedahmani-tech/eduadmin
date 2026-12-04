import { CurrencyPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import {
  AbstractControl,
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { MatButton } from '@angular/material/button';
import {
  MAT_DIALOG_DATA,
  MatDialog,
  MatDialogModule,
  MatDialogRef,
} from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIcon } from '@angular/material/icon';
import { MatInput } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { Observable, filter } from 'rxjs';
import { errorMessage, today } from '../../core/http-utils';
import {
  Enrollment,
  PAYMENT_TYPE_LABELS,
  Payment,
  PaymentRequest,
  PaymentType,
  toOptions,
} from '../../core/models';
import { EnrollmentService } from '../../services/enrollment-service';
import { PaymentService } from '../../services/payment-service';
import { DialogForm } from '../../shared/dialog-form';

const MAX_FILE_SIZE = 5 * 1024 * 1024;

/** Même contrôle que le backend, qui vérifie aussi le contenu du fichier. */
function pdfFile(control: AbstractControl<File | null>): ValidationErrors | null {
  const file = control.value;
  if (file && !file.name.toLowerCase().endsWith('.pdf')) {
    return { file: 'Le justificatif doit être un fichier PDF.' };
  }
  return file && file.size > MAX_FILE_SIZE ? { file: 'Le fichier dépasse 5 Mo.' } : null;
}

function notInFuture(control: AbstractControl<string>): ValidationErrors | null {
  return control.value > today() ? { future: true } : null;
}

/** Dépôt d'un paiement par l'étudiant, avec son justificatif PDF. */
@Component({
  selector: 'app-payment-dialog',
  imports: [
    CurrencyPipe,
    ReactiveFormsModule,
    MatButton,
    MatDialogModule,
    MatFormFieldModule,
    MatIcon,
    MatInput,
    MatSelectModule,
  ],
  templateUrl: './payment-dialog.html',
  styles: `
    .file {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 8px 12px;
      color: #64748b;
    }
    .file span {
      overflow-wrap: anywhere;
    }
    .file p {
      width: 100%;
    }
  `,
})
export class PaymentDialog {
  private readonly service = inject(PaymentService);
  /** Inscription à payer. Sans elle, l'étudiant choisit parmi ses inscriptions acceptées. */
  private readonly enrollment = inject<Enrollment | undefined>(MAT_DIALOG_DATA);

  protected readonly types = toOptions(PAYMENT_TYPE_LABELS);
  protected readonly today = today();
  protected readonly form = new FormGroup({
    enrollmentId: new FormControl<number | null>(this.enrollment?.id ?? null, Validators.required),
    amount: new FormControl<number | null>(null, [Validators.required, Validators.min(0.01)]),
    type: new FormControl<PaymentType | null>(null, Validators.required),
    date: new FormControl(this.today, {
      nonNullable: true,
      validators: [Validators.required, notInFuture],
    }),
    file: new FormControl<File | null>(null, [Validators.required, pdfFile]),
  });
  protected readonly state = new DialogForm<Payment>(this.form, inject(MatDialogRef));
  protected readonly enrollments = signal<Enrollment[]>(this.enrollment ? [this.enrollment] : []);
  protected readonly loaded = signal(false);
  protected readonly loadError = signal<string | null>(null);

  constructor() {
    if (this.enrollment) {
      return;
    }
    inject(EnrollmentService)
      .search({ status: 'APPROVED', size: 100 })
      .subscribe({
        next: ({ content }) => {
          this.enrollments.set(content);
          this.loaded.set(true);
          if (content.length === 1) {
            this.form.patchValue({ enrollmentId: content[0].id });
          }
        },
        error: (error) => this.loadError.set(errorMessage(error)),
      });
  }

  protected chooseFile(input: HTMLInputElement): void {
    const file = input.files?.[0];
    if (file) {
      this.form.controls.file.setValue(file);
      this.form.controls.file.markAsTouched();
    }
    // Permet de choisir à nouveau le même fichier après une correction
    input.value = '';
  }

  protected save(): void {
    this.state.save(() => this.service.create(this.form.getRawValue() as PaymentRequest));
  }
}

/** Ouvre le formulaire. N'émet que si un paiement a été déposé. */
export function openPaymentForm(dialog: MatDialog, enrollment?: Enrollment): Observable<Payment> {
  return dialog
    .open<PaymentDialog, Enrollment | undefined, Payment>(PaymentDialog, {
      data: enrollment,
      width: '640px',
    })
    .afterClosed()
    .pipe(filter((payment) => payment !== undefined));
}
