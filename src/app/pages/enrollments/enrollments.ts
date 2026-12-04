import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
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
import { forkJoin } from 'rxjs';
import { AuthService } from '../../core/auth-service';
import { errorMessage } from '../../core/http-utils';
import { MessageService } from '../../core/message-service';
import {
  AcademicYear,
  ENROLLMENT_STATUS_LABELS,
  Enrollment,
  Program,
  toOptions,
} from '../../core/models';
import { PagedList } from '../../core/paged-list';
import { AcademicYearService } from '../../services/academic-year-service';
import { EnrollmentService } from '../../services/enrollment-service';
import { ProgramService } from '../../services/program-service';
import { ListPanel } from '../../shared/list-panel';
import { EnrollmentActions } from './enrollment-actions';
import { EnrollmentDialog } from './enrollment-dialog';

/** Dossiers d'inscription. L'étudiant ne voit que les siens (filtrés par le backend). */
@Component({
  selector: 'app-enrollments',
  imports: [
    CurrencyPipe,
    DatePipe,
    EnrollmentActions,
    ListPanel,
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
  templateUrl: './enrollments.html',
})
export class Enrollments {
  private readonly service = inject(EnrollmentService);
  private readonly dialog = inject(MatDialog);
  private readonly messages = inject(MessageService);
  private readonly auth = inject(AuthService);

  protected readonly isStudent = this.auth.hasRole('ETUDIANT');
  protected readonly canDecide = this.auth.hasRole('SCOLARITE');
  protected readonly columns = [
    'requestedAt',
    ...(this.isStudent ? [] : ['studentName']),
    'programCode',
    'academicYear',
    'totalFees',
    // Le suivi des paiements ne concerne pas la scolarité
    ...(this.canDecide ? [] : ['remainingAmount']),
    'status',
    'actions',
  ];
  protected readonly statuses = toOptions(ENROLLMENT_STATUS_LABELS);

  protected readonly list = new PagedList<Enrollment>((query) => this.service.search(query));
  protected readonly programs = signal<Program[]>([]);
  protected readonly years = signal<AcademicYear[]>([]);
  protected readonly filters = inject(NonNullableFormBuilder).group({
    search: '',
    status: '',
    programCode: '',
    academicYearId: '',
    from: '',
    to: '',
  });

  constructor() {
    this.list.bind(this.filters);

    forkJoin({
      programs: inject(ProgramService).search({ sort: 'code,asc', size: 100 }),
      years: inject(AcademicYearService).findAll(),
    }).subscribe({
      next: ({ programs, years }) => {
        this.programs.set(programs.content);
        this.years.set(years);
      },
      error: (error) => this.messages.error(errorMessage(error)),
    });
  }

  protected statusLabel(enrollment: Enrollment): string {
    return ENROLLMENT_STATUS_LABELS[enrollment.status];
  }

  protected openForm(): void {
    this.dialog
      .open<EnrollmentDialog, void, Enrollment>(EnrollmentDialog, { width: '640px' })
      .afterClosed()
      .subscribe((saved) => {
        if (saved) {
          this.messages.success('Demande envoyée. La scolarité va la traiter.');
          this.list.reload();
        }
      });
  }
}
