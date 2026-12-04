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
import { ROLE_LABELS, User, toOptions } from '../../core/models';
import { PagedList } from '../../core/paged-list';
import { UserService } from '../../services/user-service';
import { openForm } from '../../shared/dialog-form';
import { confirm } from '../../shared/confirm-dialog';
import { ListPanel } from '../../shared/list-panel';
import { UserDialog } from './user-dialog';

/** Comptes de connexion, gérés par l'administrateur. Un compte se désactive, sans suppression. */
@Component({
  selector: 'app-users',
  imports: [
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
  templateUrl: './users.html',
})
export class Users {
  private readonly service = inject(UserService);
  private readonly dialog = inject(MatDialog);
  private readonly messages = inject(MessageService);

  private readonly auth = inject(AuthService);

  protected readonly currentUserId = this.auth.user()?.id;
  protected readonly columns = ['fullName', 'email', 'role', 'enabled', 'actions'];
  protected readonly roles = toOptions(ROLE_LABELS);

  protected readonly list = new PagedList<User>((query) => this.service.search(query));
  protected readonly filters = inject(NonNullableFormBuilder).group({
    search: '',
    role: '',
    enabled: '',
  });

  constructor() {
    this.list.bind(this.filters);
  }

  protected roleLabel(user: User): string {
    return ROLE_LABELS[user.role];
  }

  /** Crée un compte, ou modifie celui qui est donné. */
  protected openForm(user?: User): void {
    openForm<User>(this.dialog, UserDialog, user).subscribe((saved) => {
      if (saved.id === this.currentUserId) {
        // Actualise le nom affiché en haut de la page
        this.auth.setUser(saved);
      }
      this.messages.success(`Compte de ${saved.fullName} ${user ? 'modifié' : 'créé'}.`);
      this.list.reload();
    });
  }

  protected toggle(user: User): void {
    const action = user.enabled ? 'Désactiver' : 'Réactiver';
    confirm(this.dialog, {
      title: `${action} ce compte ?`,
      text: user.enabled
        ? `${user.fullName} ne pourra plus se connecter.`
        : `${user.fullName} pourra de nouveau se connecter.`,
      action,
    })
      .pipe(
        filter((confirmed) => confirmed),
        switchMap(() => this.service.setEnabled(user.id, !user.enabled)),
      )
      .subscribe({
        next: () => {
          this.messages.success(
            `Compte de ${user.fullName} ${user.enabled ? 'désactivé' : 'réactivé'}.`,
          );
          this.list.reload();
        },
        error: (error) => this.messages.error(errorMessage(error)),
      });
  }
}
