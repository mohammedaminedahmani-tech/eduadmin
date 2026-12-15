import { Component, input } from '@angular/core';
import { PAYMENT_STATUS_LABELS, Payment } from '../../core/models';

/** Statut d'un paiement, avec le motif s'il est refusé. */
@Component({
  selector: 'app-payment-status',
  template: `
    <span class="chip chip-{{ payment().status }}">{{ labels[payment().status] }}</span>
    @if (payment().rejectionReason; as reason) {
      <span class="reason">{{ reason }}</span>
    }
  `,
})
export class PaymentStatusChip {
  readonly payment = input.required<Payment>();
  protected readonly labels = PAYMENT_STATUS_LABELS;
}
