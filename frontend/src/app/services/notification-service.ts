import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { environment } from '../../environments/environment';
import { Query, toParams } from '../core/http-utils';
import { AppNotification, Page } from '../core/models';

@Injectable({ providedIn: 'root' })
export class NotificationService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/notifications`;

  search(query: Query): Observable<Page<AppNotification>> {
    return this.http.get<Page<AppNotification>>(this.url, { params: toParams(query) });
  }

  unreadCount(): Observable<number> {
    return this.http.get<{ count: number }>(`${this.url}/unread-count`).pipe(map((r) => r.count));
  }

  markAsRead(id: number): Observable<void> {
    return this.http.patch<void>(`${this.url}/${id}/read`, null);
  }

  markAllAsRead(): Observable<void> {
    return this.http.patch<void>(`${this.url}/read-all`, null);
  }
}
