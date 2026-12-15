import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Query, toParams } from '../core/http-utils';
import { Page, Student, StudentRequest } from '../core/models';

@Injectable({ providedIn: 'root' })
export class StudentService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/students`;

  search(query: Query): Observable<Page<Student>> {
    return this.http.get<Page<Student>>(this.url, { params: toParams(query) });
  }

  create(student: StudentRequest): Observable<Student> {
    return this.http.post<Student>(this.url, student);
  }

  update(code: string, student: StudentRequest): Observable<Student> {
    return this.http.put<Student>(`${this.url}/${encodeURIComponent(code)}`, student);
  }

  delete(code: string): Observable<void> {
    return this.http.delete<void>(`${this.url}/${encodeURIComponent(code)}`);
  }
}
