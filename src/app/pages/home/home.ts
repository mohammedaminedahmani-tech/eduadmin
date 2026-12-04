import { DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatIcon } from '@angular/material/icon';
import { MatProgressBar } from '@angular/material/progress-bar';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth-service';
import { errorMessage } from '../../core/http-utils';
import { MENU } from '../../core/menu';
import { Dashboard, ROLE_LABELS } from '../../core/models';
import { DashboardService } from '../../services/dashboard-service';
import { ChartCard } from '../../shared/chart-card';

/** Tableau de bord. Le backend choisit les indicateurs selon le rôle. */
@Component({
  selector: 'app-home',
  imports: [ChartCard, DecimalPipe, MatButton, MatIcon, MatProgressBar, RouterLink],
  templateUrl: './home.html',
  styleUrl: './home.css',
})
export class Home {
  private readonly auth = inject(AuthService);
  private readonly service = inject(DashboardService);

  protected readonly user = this.auth.user;
  protected readonly roleLabels = ROLE_LABELS;
  protected readonly shortcuts = MENU.filter((item) => this.auth.hasRole(...item.roles));
  protected readonly dashboard = signal<Dashboard | null>(null);
  protected readonly error = signal<string | null>(null);

  constructor() {
    this.load();
  }

  protected load(): void {
    this.error.set(null);
    this.service.load().subscribe({
      next: (dashboard) => this.dashboard.set(dashboard),
      error: (error) => this.error.set(errorMessage(error)),
    });
  }
}
