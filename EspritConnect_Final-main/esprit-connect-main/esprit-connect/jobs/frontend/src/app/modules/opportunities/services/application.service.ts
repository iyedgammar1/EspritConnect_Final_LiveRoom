import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { ApplicationStatus } from '../models/enums';

export interface ApplicationDTO {
  id: number;
  opportunityId: number;
  opportunityTitle: string;
  candidateId: number;
  candidateName: string;
  cvUrl: string;
  coverLetter?: string;
  status: ApplicationStatus;
  submittedAt: string;
  updatedAt: string;
}

export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
}

@Injectable({ providedIn: 'root' })
export class ApplicationService {
  private readonly http = inject(HttpClient);
  private readonly api = environment.apiUrl;

  /** POST /opportunities/{id}/apply - multipart : data (json) + cv (PDF) */
  apply(opportunityId: number, coverLetter: string | null, cvFile: File): Observable<ApplicationDTO> {
    const formData = new FormData();
    formData.append('data', new Blob([JSON.stringify({ coverLetter })], { type: 'application/json' }));
    formData.append('cv', cvFile);
    return this.http.post<ApplicationDTO>(`${this.api}/opportunities/${opportunityId}/apply`, formData);
  }

  /** GET /me/applications */
  myApplications(page = 0, size = 10): Observable<Page<ApplicationDTO>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<Page<ApplicationDTO>>(`${this.api}/me/applications`, { params });
  }

  /** GET /opportunities/{id}/applications */
  applicationsForOpportunity(opportunityId: number, page = 0, size = 10): Observable<Page<ApplicationDTO>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<Page<ApplicationDTO>>(`${this.api}/opportunities/${opportunityId}/applications`, { params });
  }

  /** PATCH /applications/{id}/status */
  updateStatus(applicationId: number, status: ApplicationStatus): Observable<ApplicationDTO> {
    return this.http.patch<ApplicationDTO>(`${this.api}/applications/${applicationId}/status`, { status });
  }
}
