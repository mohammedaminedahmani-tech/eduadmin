import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, inject, input, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIcon } from '@angular/material/icon';
import { MatProgressBar } from '@angular/material/progress-bar';
import { MatTableModule } from '@angular/material/table';
import { RouterLink } from '@angular/router';
import { forkJoin, map, of } from 'rxjs';
import { AuthService } from '../../core/auth-service';
import { errorMessage } from '../../core/http-utils';
import { MessageService } from '../../core/message-service';
import {
  ACTION_LABELS,
  ENROLLMENT_STATUS_LABELS,
  Enrollment,
  HistoryEntry,
  PAYMENT_TYPE_LABELS,
  Payment,
} from '../../core/models';
import { EnrollmentService } from '../../services/enrollment-service';
import { PaymentService } from '../../services/payment-service';
import { PaymentActions } from '../payments/payment-actions';
import { openPaymentForm } from '../payments/payment-dialog';
import { PaymentStatusChip } from '../payments/payment-status';
import { EnrollmentActions } from './enrollment-actions';

/** Dossier complet : montants, paiements et historique. */
@Component({
  selector: 'app-enrollment-detail',
  imports: [
    CurrencyPipe,
    DatePipe,
    EnrollmentActions,
    PaymentActions,
    PaymentStatusChip,
    RouterLink,
    MatButton,
    MatIcon,
    MatProgressBar,
    MatTableModule,
  ],
  templateUrl: './enrollment-detail.html',
  styleUrl: './enrollment-detail.css',
})
export class EnrollmentDetail implements OnInit {
  private readonly enrollmentService = inject(EnrollmentService);
  private readonly paymentService = inject(PaymentService);
  private readonly dialog = inject(MatDialog);
  private readonly messages = inject(MessageService);
  private readonly auth = inject(AuthService);

  /** Numéro du dossier, lu dans l'adresse de la page. */
  readonly id = input.required<string>();

  protected readonly isStudent = this.auth.hasRole('ETUDIANT');
  protected readonly canDecide = this.auth.hasRole('SCOLARITE');
  /** La scolarité n'a pas accès aux paiements. */
  protected readonly canSeePayments = this.auth.hasRole('COMPTABLE', 'ETUDIANT');

  protected readonly statusLabels = ENROLLMENT_STATUS_LABELS;
  protected readonly actionLabels = ACTION_LABELS;
  protected readonly paymentColumns = ['date', 'type', 'amount', 'status', 'actions'];

  protected readonly enrollment = signal<Enrollment | null>(null);
  protected readonly payments = signal<Payment[]>([]);
  protected readonly history = signal<HistoryEntry[]>([]);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    const id = Number(this.id());
    this.error.set(null);
    forkJoin({
      enrollment: this.enrollmentService.find(id),
      history: this.enrollmentService.history(id),
      payments: this.canSeePayments
        ? this.paymentService
            .search({ enrollmentId: id, sort: 'date,desc', size: 100 })
            .pipe(map((page) => page.content))
        : of([]),
    }).subscribe({
      next: ({ enrollment, history, payments }) => {
        this.enrollment.set(enrollment);
        this.history.set(history);
        this.payments.set(payments);
      },
      error: (error) => this.error.set(errorMessage(error)),
    });
  }

  protected typeLabel(payment: Payment): string {
    return PAYMENT_TYPE_LABELS[payment.type];
  }

  protected pay(enrollment: Enrollment): void {
    openPaymentForm(this.dialog, enrollment).subscribe(() => {
      this.messages.success('Paiement envoyé. Le comptable va le vérifier.');
      this.load();
    });
  }
}
