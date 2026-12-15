import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Query, toParams } from '../core/http-utils';
import { Page, User, UserRequest } from '../core/models';

@Injectable({ providedIn: 'root' })
export class UserService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/users`;

  search(query: Query): Observable<Page<User>> {
    return this.http.get<Page<User>>(this.url, { params: toParams(query) });
  }

  create(user: UserRequest): Observable<User> {
    return this.http.post<User>(this.url, user);
  }

  update(id: number, user: UserRequest): Observable<User> {
    return this.http.put<User>(`${this.url}/${id}`, user);
  }

  setEnabled(id: number, enabled: boolean): Observable<User> {
    return this.http.patch<User>(`${this.url}/${id}/enabled`, { enabled });
  }
}
