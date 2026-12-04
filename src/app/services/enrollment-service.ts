import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Query, toParams } from '../core/http-utils';
import { Enrollment, HistoryEntry, Page } from '../core/models';

@Injectable({ providedIn: 'root' })
export class EnrollmentService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/enrollments`;

  search(query: Query): Observable<Page<Enrollment>> {
    return this.http.get<Page<Enrollment>>(this.url, { params: toParams(query) });
  }

  find(id: number): Observable<Enrollment> {
    return this.http.get<Enrollment>(`${this.url}/${id}`);
  }

  history(id: number): Observable<HistoryEntry[]> {
    return this.http.get<HistoryEntry[]>(`${this.url}/${id}/history`);
  }

  create(request: { programId: number; academicYearId: number }): Observable<Enrollment> {
    return this.http.post<Enrollment>(this.url, request);
  }

  approve(id: number): Observable<Enrollment> {
    return this.http.patch<Enrollment>(`${this.url}/${id}/approve`, null);
  }

  reject(id: number, reason: string): Observable<Enrollment> {
    return this.http.patch<Enrollment>(`${this.url}/${id}/reject`, { reason });
  }
}
