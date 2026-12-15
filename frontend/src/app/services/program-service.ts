import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Query, toParams } from '../core/http-utils';
import { Page, Program, ProgramRequest } from '../core/models';

@Injectable({ providedIn: 'root' })
export class ProgramService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/programs`;

  search(query: Query): Observable<Page<Program>> {
    return this.http.get<Page<Program>>(this.url, { params: toParams(query) });
  }

  create(program: ProgramRequest): Observable<Program> {
    return this.http.post<Program>(this.url, program);
  }

  update(id: number, program: ProgramRequest): Observable<Program> {
    return this.http.put<Program>(`${this.url}/${id}`, program);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}
