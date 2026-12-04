import { Component, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { startWith } from 'rxjs';
import { AuthService } from '../../core/auth-service';
import { ROLE_LABELS, Role, User, toOptions } from '../../core/models';
import { UserService } from '../../services/user-service';
import { DialogForm } from '../../shared/dialog-form';

/** Formulaire de création ou de modification d'un compte. */
@Component({
  selector: 'app-user-dialog',
  imports: [
    ReactiveFormsModule,
    MatButton,
    MatDialogModule,
    MatFormFieldModule,
    MatInput,
    MatSelectModule,
  ],
  templateUrl: './user-dialog.html',
})
export class UserDialog {
  private readonly service = inject(UserService);
  protected readonly user = inject<User | undefined>(MAT_DIALOG_DATA);
  protected readonly roles = toOptions(ROLE_LABELS);

  protected readonly form = new FormGroup({
    fullName: new FormControl(this.user?.fullName ?? '', {
      nonNullable: true,
      validators: [Validators.required, Validators.pattern(/\S/), Validators.maxLength(120)],
    }),
    email: new FormControl(this.user?.email ?? '', {
      nonNullable: true,
      validators: [Validators.required, Validators.email, Validators.maxLength(120)],
    }),
    role: new FormControl<Role | null>(this.user?.role ?? null, Validators.required),
    studentCode: new FormControl(this.user?.studentCode ?? '', {
      nonNullable: true,
      validators: Validators.required,
    }),
    password: new FormControl('', {
      nonNullable: true,
      validators: [
        Validators.minLength(8),
        Validators.maxLength(72),
        ...(this.user ? [] : [Validators.required]),
      ],
    }),
  });
  protected readonly state = new DialogForm<User>(this.form, inject(MatDialogRef));

  constructor() {
    const { role, studentCode } = this.form.controls;
    // Le code étudiant n'existe que pour un compte étudiant
    role.valueChanges
      .pipe(startWith(role.value), takeUntilDestroyed())
      .subscribe((value) => (value === 'ETUDIANT' ? studentCode.enable() : studentCode.disable()));

    // Un administrateur ne peut pas changer son propre profil
    if (this.user?.id === inject(AuthService).user()?.id) {
      role.disable({ emitEvent: false });
    }
  }

  protected save(): void {
    this.state.save(() => {
      const { role, password, studentCode, ...value } = this.form.getRawValue();
      const request = {
        ...value,
        role: role!,
        password: password || null,
        studentCode: role === 'ETUDIANT' ? studentCode.trim() : null,
      };
      return this.user ? this.service.update(this.user.id, request) : this.service.create(request);
    });
  }
}
