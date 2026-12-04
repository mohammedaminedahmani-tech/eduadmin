import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Query, toParams } from '../core/http-utils';
import { Page, Program } from '../core/models';

@Injectable({ providedIn: 'root' })
export class ProgramService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/programs`;

  search(query: Query): Observable<Page<Program>> {
    return this.http.get<Page<Program>>(this.url, { params: toParams(query) });
  }
}
