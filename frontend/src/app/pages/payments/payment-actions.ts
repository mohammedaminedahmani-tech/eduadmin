import { CurrencyPipe } from '@angular/common';
import { Component, inject, input, output } from '@angular/core';
import { MatButton, MatIconButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIcon } from '@angular/material/icon';
import { MatTooltip } from '@angular/material/tooltip';
import { filter, switchMap } from 'rxjs';
import { AuthService } from '../../core/auth-service';
import { errorMessage } from '../../core/http-utils';
import { MessageService } from '../../core/message-service';
import { Payment } from '../../core/models';
import { PaymentService } from '../../services/payment-service';
import { confirm } from '../../shared/confirm-dialog';
import { askReason } from '../../shared/reason-dialog';

/** Ouverture du justificatif, et décision du comptable sur un paiement à vérifier. */
@Component({
  selector: 'app-payment-actions',
  imports: [MatButton, MatIcon, MatIconButton, MatTooltip],
  providers: [CurrencyPipe],
  template: `
    @if (payment().hasFile) {
      <button
        matIconButton
        matTooltip="Ouvrir le justificatif"
        aria-label="Ouvrir le justificatif"
        (click)="openFile()"
      >
        <mat-icon>picture_as_pdf</mat-icon>
      </button>
    }
    @if (canDecide && payment().status === 'CREATED') {
      <button matButton (click)="reject()">Refuser</button>
      <button matButton="tonal" (click)="validate()">Valider</button>
    }
  `,
})
export class PaymentActions {
  private readonly service = inject(PaymentService);
  private readonly dialog = inject(MatDialog);
  private readonly messages = inject(MessageService);
  private readonly currency = inject(CurrencyPipe);

  readonly payment = input.required<Payment>();
  readonly changed = output<void>();

  protected readonly canDecide = inject(AuthService).hasRole('COMPTABLE');

  protected openFile(): void {
    // L'onglet s'ouvre dès le clic, sinon le navigateur le bloque comme une publicité
    const tab = window.open('', '_blank');
    this.service.file(this.payment().id).subscribe({
      next: (file) => {
        const url = URL.createObjectURL(file);
        if (tab) {
          tab.location.href = url;
        } else {
          this.messages.error("Autorisez les fenêtres pour ce site afin d'ouvrir le justificatif.");
        }
        setTimeout(() => URL.revokeObjectURL(url), 60_000);
      },
      error: () => {
        tab?.close();
        this.messages.error("Le justificatif n'a pas pu être ouvert.");
      },
    });
  }

  protected validate(): void {
    const { id, studentName, amount } = this.payment();
    confirm(this.dialog, {
      title: 'Valider ce paiement ?',
      text: `${this.currency.transform(amount)} seront ajoutés au dossier de ${studentName}. Cette action est définitive.`,
      action: 'Valider',
    })
      .pipe(
        filter((confirmed) => confirmed),
        switchMap(() => this.service.validate(id)),
      )
      .subscribe({
        next: () => this.done(`Paiement de ${studentName} validé.`),
        error: (error) => this.fail(error),
      });
  }

  protected reject(): void {
    const { id, studentName } = this.payment();
    askReason(this.dialog, `Refuser le paiement de ${studentName}`)
      .pipe(switchMap((reason) => this.service.reject(id, reason)))
      .subscribe({
        next: () => this.done(`Paiement de ${studentName} refusé.`),
        error: (error) => this.fail(error),
      });
  }

  /** Un refus vient souvent d'un dossier déjà traité par un collègue : on actualise aussi. */
  private fail(error: unknown): void {
    this.messages.error(errorMessage(error));
    this.changed.emit();
  }

  private done(message: string): void {
    this.messages.success(message);
    this.changed.emit();
  }
}
