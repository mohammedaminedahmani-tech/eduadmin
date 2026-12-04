import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { MatButton, MatIconButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIcon } from '@angular/material/icon';
import { MatProgressBar } from '@angular/material/progress-bar';
import { MatTableModule } from '@angular/material/table';
import { MatTooltip } from '@angular/material/tooltip';
import { filter, switchMap } from 'rxjs';
import { errorMessage } from '../../core/http-utils';
import { MessageService } from '../../core/message-service';
import { AcademicYear } from '../../core/models';
import { AcademicYearService } from '../../services/academic-year-service';
import { confirm } from '../../shared/confirm-dialog';
import { AcademicYearDialog } from './academic-year-dialog';

/** Années universitaires. Liste courte, donc sans filtre ni pagination. */
@Component({
  selector: 'app-academic-years',
  imports: [
    DatePipe,
    MatButton,
    MatIcon,
    MatIconButton,
    MatProgressBar,
    MatTableModule,
    MatTooltip,
  ],
  templateUrl: './academic-years.html',
})
export class AcademicYears {
  private readonly service = inject(AcademicYearService);
  private readonly dialog = inject(MatDialog);
  private readonly messages = inject(MessageService);

  protected readonly columns = ['label', 'startDate', 'endDate', 'enrollmentOpen', 'actions'];
  protected readonly years = signal<AcademicYear[]>([]);
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);

  constructor() {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.service.findAll().subscribe({
      next: (years) => {
        this.years.set(years);
        this.loading.set(false);
      },
      error: (error) => {
        this.error.set(errorMessage(error));
        this.loading.set(false);
      },
    });
  }

  /** Ajoute une année, ou modifie celle qui est donnée. */
  protected openForm(year?: AcademicYear): void {
    this.dialog
      .open<AcademicYearDialog, AcademicYear | undefined, AcademicYear>(AcademicYearDialog, {
        data: year,
        width: '560px',
      })
      .afterClosed()
      .subscribe((saved) => {
        if (saved) {
          this.messages.success(`Année ${saved.label} ${year ? 'modifiée' : 'ajoutée'}.`);
          this.load();
        }
      });
  }

  protected remove(year: AcademicYear): void {
    confirm(this.dialog, {
      title: 'Supprimer cette année ?',
      text: `L'année ${year.label} sera supprimée définitivement.`,
      action: 'Supprimer',
    })
      .pipe(
        filter((confirmed) => confirmed),
        switchMap(() => this.service.delete(year.id)),
      )
      .subscribe({
        next: () => {
          this.messages.success(`Année ${year.label} supprimée.`);
          this.load();
        },
        error: (error) => this.messages.error(errorMessage(error)),
      });
  }
}
