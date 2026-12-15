import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { AcademicYear, AcademicYearRequest } from '../core/models';

@Injectable({ providedIn: 'root' })
export class AcademicYearService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/academic-years`;

  findAll(): Observable<AcademicYear[]> {
    return this.http.get<AcademicYear[]>(this.url);
  }

  create(year: AcademicYearRequest): Observable<AcademicYear> {
    return this.http.post<AcademicYear>(this.url, year);
  }

  update(id: number, year: AcademicYearRequest): Observable<AcademicYear> {
    return this.http.put<AcademicYear>(`${this.url}/${id}`, year);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}
