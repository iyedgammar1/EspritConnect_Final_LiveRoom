import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { CompanyDTO } from '../models/opportunity.model';

export interface CompanyCreateRequest {
  name: string;
  sector?: string;
  size?: string;
  website?: string;
  description?: string;
}

export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
}

@Injectable({ providedIn: 'root' })
export class CompanyService {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/companies`;
  private readonly adminBase = `${environment.apiUrl}/admin/companies`;

  /** POST /companies */
  create(req: CompanyCreateRequest): Observable<CompanyDTO> {
    return this.http.post<CompanyDTO>(this.base, req);
  }

  /** GET /companies?verified=true&page&size */
  list(verified?: boolean, page = 0, size = 50): Observable<Page<CompanyDTO>> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (verified !== undefined) params = params.set('verified', verified);
    return this.http.get<Page<CompanyDTO>>(this.base, { params });
  }

  /** GET /companies/{id} */
  getById(id: number): Observable<CompanyDTO> {
    return this.http.get<CompanyDTO>(`${this.base}/${id}`);
  }

  /** PUT /companies/{id} */
  update(id: number, req: CompanyCreateRequest): Observable<CompanyDTO> {
    return this.http.put<CompanyDTO>(`${this.base}/${id}`, req);
  }

  /** DELETE /companies/{id} */
  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/${id}`);
  }

  /** PATCH /admin/companies/{id}/verify */
  verify(id: number): Observable<CompanyDTO> {
    return this.http.patch<CompanyDTO>(`${this.adminBase}/${id}/verify`, {});
  }
}
