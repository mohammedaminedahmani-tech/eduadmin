import { Component, inject } from '@angular/core';
import { MatIcon } from '@angular/material/icon';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth-service';
import { MENU } from '../../core/menu';
import { ROLE_LABELS } from '../../core/models';

/** Accueil : salutation et raccourcis selon le rôle. */
@Component({
  selector: 'app-home',
  imports: [MatIcon, RouterLink],
  templateUrl: './home.html',
  styleUrl: './home.css',
})
export class Home {
  private readonly auth = inject(AuthService);
  protected readonly user = this.auth.user;
  protected readonly roleLabels = ROLE_LABELS;
  protected readonly shortcuts = MENU.filter((item) => this.auth.hasRole(...item.roles));
}
