import { BreakpointObserver } from '@angular/cdk/layout';
import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatButton, MatIconButton } from '@angular/material/button';
import { MatIcon } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { MatSidenavModule } from '@angular/material/sidenav';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { map } from 'rxjs';
import { AuthService } from '../core/auth-service';
import { MENU } from '../core/menu';
import { MessageService } from '../core/message-service';
import { ROLE_LABELS } from '../core/models';
import { NotificationBell } from './notification-bell';

/** Cadre de l'application : menu latéral, barre du haut et page affichée. */
@Component({
  selector: 'app-layout',
  imports: [
    MatButton,
    MatIcon,
    MatIconButton,
    MatMenuModule,
    MatSidenavModule,
    NotificationBell,
    RouterLink,
    RouterLinkActive,
    RouterOutlet,
  ],
  templateUrl: './layout.html',
  styleUrl: './layout.css',
})
export class Layout {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly messages = inject(MessageService);

  protected readonly user = this.auth.user;
  protected readonly roleLabels = ROLE_LABELS;
  protected readonly menu = MENU.filter((item) => this.auth.hasRole(...item.roles));

  /** Sur petit écran, le menu se ferme et s'ouvre par-dessus la page. */
  protected readonly isMobile = toSignal(
    inject(BreakpointObserver)
      .observe('(max-width: 900px)')
      .pipe(map((state) => state.matches)),
    { requireSync: true },
  );

  constructor() {
    // Au chargement de l'application, vérifie que le profil n'a pas changé
    const role = this.user()?.role;
    this.auth.refresh().subscribe({
      next: (user) => {
        if (user.role !== role) {
          this.logout();
          this.messages.error('Votre profil a été modifié, reconnectez-vous.');
        }
      },
      // Serveur injoignable : la page affiche déjà sa propre erreur
      error: () => undefined,
    });
  }

  protected logout(): void {
    this.auth.logout();
    this.router.navigateByUrl('/login');
  }
}
