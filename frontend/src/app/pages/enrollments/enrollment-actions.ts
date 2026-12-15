import { Component, inject, input, output } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { filter, switchMap } from 'rxjs';
import { errorMessage } from '../../core/http-utils';
import { MessageService } from '../../core/message-service';
import { Enrollment } from '../../core/models';
import { EnrollmentService } from '../../services/enrollment-service';
import { confirm } from '../../shared/confirm-dialog';
import { askReason } from '../../shared/reason-dialog';

/** Boutons de la scolarité pour accepter ou refuser une demande en attente. */
@Component({
  selector: 'app-enrollment-actions',
  imports: [MatButton],
  template: `
    @if (enrollment().status === 'PENDING') {
      <button matButton (click)="reject()">Refuser</button>
      <button matButton="tonal" (click)="approve()">Accepter</button>
    }
  `,
})
export class EnrollmentActions {
  private readonly service = inject(EnrollmentService);
  private readonly dialog = inject(MatDialog);
  private readonly messages = inject(MessageService);

  readonly enrollment = input.required<Enrollment>();
  readonly changed = output<void>();

  protected approve(): void {
    const { id, studentName, programName } = this.enrollment();
    confirm(this.dialog, {
      title: 'Accepter cette demande ?',
      text: `${studentName} occupera une place en « ${programName} » et pourra payer ses frais.`,
      action: 'Accepter',
    })
      .pipe(
        filter((confirmed) => confirmed),
        switchMap(() => this.service.approve(id)),
      )
      .subscribe({
        next: () => this.done(`Inscription de ${studentName} acceptée.`),
        error: (error) => this.fail(error),
      });
  }

  protected reject(): void {
    const { id, studentName } = this.enrollment();
    askReason(this.dialog, `Refuser la demande de ${studentName}`)
      .pipe(switchMap((reason) => this.service.reject(id, reason)))
      .subscribe({
        next: () => this.done(`Demande de ${studentName} refusée.`),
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
