import { CurrencyPipe } from '@angular/common';
import { Component, inject } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { MatButton, MatIconButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIcon } from '@angular/material/icon';
import { MatInput } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatSortModule } from '@angular/material/sort';
import { MatTableModule } from '@angular/material/table';
import { MatTooltip } from '@angular/material/tooltip';
import { filter, switchMap } from 'rxjs';
import { AuthService } from '../../core/auth-service';
import { errorMessage } from '../../core/http-utils';
import { MessageService } from '../../core/message-service';
import { Program } from '../../core/models';
import { PagedList } from '../../core/paged-list';
import { ProgramService } from '../../services/program-service';
import { confirm } from '../../shared/confirm-dialog';
import { ListPanel } from '../../shared/list-panel';
import { ProgramDialog } from './program-dialog';

/** Filières : gérées par la scolarité, consultées par l'étudiant. */
@Component({
  selector: 'app-programs',
  imports: [
    CurrencyPipe,
    ListPanel,
    ReactiveFormsModule,
    MatButton,
    MatFormFieldModule,
    MatIcon,
    MatIconButton,
    MatInput,
    MatSelectModule,
    MatSortModule,
    MatTableModule,
    MatTooltip,
  ],
  templateUrl: './programs.html',
})
export class Programs {
  private readonly service = inject(ProgramService);
  private readonly dialog = inject(MatDialog);
  private readonly messages = inject(MessageService);

  protected readonly canEdit = inject(AuthService).hasRole('SCOLARITE');
  protected readonly columns = [
    'code',
    'name',
    'annualFees',
    'capacity',
    'remainingSeats',
    'active',
    ...(this.canEdit ? ['actions'] : []),
  ];

  protected readonly list = new PagedList<Program>((query) => this.service.search(query));
  protected readonly filters = inject(NonNullableFormBuilder).group({ search: '', active: '' });

  constructor() {
    this.list.bind(this.filters);
  }

  /** Ajoute une filière, ou modifie celle qui est donnée. */
  protected openForm(program?: Program): void {
    this.dialog
      .open<ProgramDialog, Program | undefined, Program>(ProgramDialog, {
        data: program,
        width: '640px',
      })
      .afterClosed()
      .subscribe((saved) => {
        if (saved) {
          this.messages.success(`Filière ${saved.code} ${program ? 'modifiée' : 'ajoutée'}.`);
          this.list.reload();
        }
      });
  }

  protected remove(program: Program): void {
    confirm(this.dialog, {
      title: 'Supprimer cette filière ?',
      text: `La filière « ${program.name} » sera supprimée définitivement.`,
      action: 'Supprimer',
    })
      .pipe(
        filter((confirmed) => confirmed),
        switchMap(() => this.service.delete(program.id)),
      )
      .subscribe({
        next: () => {
          this.messages.success(`Filière ${program.code} supprimée.`);
          this.list.reload();
        },
        error: (error) => this.messages.error(errorMessage(error)),
      });
  }
}
