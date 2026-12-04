import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, inject } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIcon } from '@angular/material/icon';
import { MatInput } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatSortModule } from '@angular/material/sort';
import { MatTableModule } from '@angular/material/table';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth-service';
import { MessageService } from '../../core/message-service';
import { PAYMENT_STATUS_LABELS, PAYMENT_TYPE_LABELS, Payment, toOptions } from '../../core/models';
import { PagedList } from '../../core/paged-list';
import { PaymentService } from '../../services/payment-service';
import { ListPanel } from '../../shared/list-panel';
import { PaymentActions } from './payment-actions';
import { openPaymentForm } from './payment-dialog';
import { PaymentStatusChip } from './payment-status';

/** Paiements. L'étudiant ne voit que les siens (filtrés par le backend). */
@Component({
  selector: 'app-payments',
  imports: [
    CurrencyPipe,
    DatePipe,
    ListPanel,
    PaymentActions,
    PaymentStatusChip,
    ReactiveFormsModule,
    RouterLink,
    MatButton,
    MatFormFieldModule,
    MatIcon,
    MatInput,
    MatSelectModule,
    MatSortModule,
    MatTableModule,
  ],
  templateUrl: './payments.html',
})
export class Payments {
  private readonly service = inject(PaymentService);
  private readonly dialog = inject(MatDialog);
  private readonly messages = inject(MessageService);

  protected readonly isStudent = inject(AuthService).hasRole('ETUDIANT');
  protected readonly columns = [
    'date',
    ...(this.isStudent ? [] : ['studentName']),
    'enrollment',
    'type',
    'amount',
    'status',
    'actions',
  ];
  protected readonly statuses = toOptions(PAYMENT_STATUS_LABELS);
  protected readonly types = toOptions(PAYMENT_TYPE_LABELS);

  protected readonly list = new PagedList<Payment>((query) => this.service.search(query));
  protected readonly filters = inject(NonNullableFormBuilder).group({
    search: '',
    status: '',
    type: '',
    from: '',
    to: '',
  });

  constructor() {
    this.list.bind(this.filters);
  }

  protected typeLabel(payment: Payment): string {
    return PAYMENT_TYPE_LABELS[payment.type];
  }

  protected openForm(): void {
    openPaymentForm(this.dialog).subscribe(() => {
      this.messages.success('Paiement envoyé. Le comptable va le vérifier.');
      this.list.reload();
    });
  }
}
