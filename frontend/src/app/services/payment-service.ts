import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Query, toParams } from '../core/http-utils';
import { Page, Payment, PaymentRequest } from '../core/models';

@Injectable({ providedIn: 'root' })
export class PaymentService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/payments`;

  search(query: Query): Observable<Page<Payment>> {
    return this.http.get<Page<Payment>>(this.url, { params: toParams(query) });
  }

  create(payment: PaymentRequest): Observable<Payment> {
    const data = new FormData();
    data.append('file', payment.file);
    data.append('date', payment.date);
    data.append('amount', String(payment.amount));
    data.append('type', payment.type);
    data.append('enrollmentId', String(payment.enrollmentId));
    return this.http.post<Payment>(this.url, data);
  }

  /** Le justificatif est protégé : il faut passer par HttpClient pour envoyer le jeton. */
  file(id: number): Observable<Blob> {
    return this.http.get(`${this.url}/${id}/file`, { responseType: 'blob' });
  }

  validate(id: number): Observable<Payment> {
    return this.http.patch<Payment>(`${this.url}/${id}/validate`, null);
  }

  reject(id: number, reason: string): Observable<Payment> {
    return this.http.patch<Payment>(`${this.url}/${id}/reject`, { reason });
  }
}
