import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { MatButton, MatIconButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIcon } from '@angular/material/icon';
import { MatInput } from '@angular/material/input';
import { MatPaginator } from '@angular/material/paginator';
import { MatProgressBar } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { MatSortModule } from '@angular/material/sort';
import { MatTableModule } from '@angular/material/table';
import { MatTooltip } from '@angular/material/tooltip';
import { debounceTime, filter, switchMap } from 'rxjs';
import { AuthService } from '../../core/auth-service';
import { errorMessage } from '../../core/http-utils';
import { MessageService } from '../../core/message-service';
import { Program, Student } from '../../core/models';
import { PagedList } from '../../core/paged-list';
import { ProgramService } from '../../services/program-service';
import { StudentService } from '../../services/student-service';
import { confirm } from '../../shared/confirm-dialog';
import { StudentDialog } from './student-dialog';

@Component({
  selector: 'app-students',
  imports: [
    ReactiveFormsModule,
    MatButton,
    MatFormFieldModule,
    MatIcon,
    MatIconButton,
    MatInput,
    MatPaginator,
    MatProgressBar,
    MatSelectModule,
    MatSortModule,
    MatTableModule,
    MatTooltip,
  ],
  templateUrl: './students.html',
})
export class Students {
  private readonly studentService = inject(StudentService);
  private readonly dialog = inject(MatDialog);
  private readonly messages = inject(MessageService);

  /** Seule la scolarité peut modifier ; le comptable consulte. */
  protected readonly canEdit = inject(AuthService).hasRole('SCOLARITE');
  protected readonly columns = [
    'code',
    'lastName',
    'firstName',
    'email',
    'phone',
    'programCode',
    ...(this.canEdit ? ['actions'] : []),
  ];

  protected readonly list = new PagedList<Student>((query) => this.studentService.search(query));
  protected readonly programs = signal<Program[]>([]);
  protected readonly filters = inject(NonNullableFormBuilder).group({
    search: '',
    programCode: '',
  });

  constructor() {
    this.filters.valueChanges
      .pipe(debounceTime(300), takeUntilDestroyed())
      .subscribe(() => this.list.filter(this.filters.getRawValue()));
    this.list.reload();

    inject(ProgramService)
      .search({ size: 100 })
      .subscribe({
        next: (page) => this.programs.set(page.content),
        error: (error) => this.messages.error(errorMessage(error)),
      });
  }

  /** Ajoute un étudiant, ou modifie celui qui est donné. */
  protected openForm(student?: Student): void {
    this.dialog
      .open<StudentDialog, Student | undefined, Student>(StudentDialog, {
        data: student,
        width: '640px',
      })
      .afterClosed()
      .subscribe((saved) => {
        if (saved) {
          const name = `${saved.firstName} ${saved.lastName}`;
          this.messages.success(`${name} : fiche ${student ? 'modifiée' : 'ajoutée'}.`);
          this.list.reload();
        }
      });
  }

  protected remove(student: Student): void {
    const name = `${student.firstName} ${student.lastName}`;
    confirm(this.dialog, {
      title: 'Supprimer cet étudiant ?',
      text: `La fiche « ${name} » et son compte de connexion seront supprimés définitivement.`,
      action: 'Supprimer',
    })
      .pipe(
        filter((confirmed) => confirmed),
        switchMap(() => this.studentService.delete(student.code)),
      )
      .subscribe({
        next: () => {
          this.messages.success(`${name} : fiche supprimée.`);
          this.list.reload();
        },
        error: (error) => this.messages.error(errorMessage(error)),
      });
  }
}
