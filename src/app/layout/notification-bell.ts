import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatBadge } from '@angular/material/badge';
import { MatButton, MatIconButton } from '@angular/material/button';
import { MatIcon } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { EMPTY, catchError, switchMap, timer } from 'rxjs';
import { errorMessage } from '../core/http-utils';
import { MessageService } from '../core/message-service';
import { AppNotification } from '../core/models';
import { NotificationService } from '../services/notification-service';

const REFRESH_MS = 30_000;

/** Cloche : nombre de notifications non lues et liste des dernières. */
@Component({
  selector: 'app-notification-bell',
  imports: [DatePipe, MatBadge, MatButton, MatIcon, MatIconButton, MatMenuModule],
  templateUrl: './notification-bell.html',
  styleUrl: './notification-bell.css',
})
export class NotificationBell {
  private readonly service = inject(NotificationService);
  private readonly messages = inject(MessageService);

  protected readonly unread = signal(0);
  protected readonly items = signal<AppNotification[]>([]);
  protected readonly loading = signal(false);

  constructor() {
    // Le compteur est actualisé toutes les 30 secondes ; une erreur passagère est ignorée
    timer(0, REFRESH_MS)
      .pipe(
        switchMap(() => this.service.unreadCount().pipe(catchError(() => EMPTY))),
        takeUntilDestroyed(),
      )
      .subscribe((count) => this.unread.set(count));
  }

  protected load(): void {
    this.loading.set(true);
    this.service.search({ size: 8 }).subscribe({
      next: (page) => {
        this.items.set(page.content);
        this.loading.set(false);
      },
      error: (error) => this.fail(error),
    });
  }

  protected read(item: AppNotification): void {
    if (item.read) {
      return;
    }
    this.service.markAsRead(item.id).subscribe({
      next: () => {
        this.items.update((list) => list.map((n) => (n.id === item.id ? { ...n, read: true } : n)));
        this.unread.update((count) => Math.max(count - 1, 0));
      },
      error: (error) => this.fail(error),
    });
  }

  protected readAll(): void {
    this.service.markAllAsRead().subscribe({
      next: () => {
        this.items.update((list) => list.map((n) => ({ ...n, read: true })));
        this.unread.set(0);
      },
      error: (error) => this.fail(error),
    });
  }

  private fail(error: unknown): void {
    this.loading.set(false);
    this.messages.error(errorMessage(error));
  }
}
