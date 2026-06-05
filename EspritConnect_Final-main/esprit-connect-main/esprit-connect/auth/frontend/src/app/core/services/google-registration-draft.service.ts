import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface GoogleRegistrationDraft {
  providerId: string;
  email: string;
  firstName: string;
  lastName: string;
  pictureUrl: string | null;
}

@Injectable({ providedIn: 'root' })
export class GoogleRegistrationDraftService {
  private http = inject(HttpClient);

  fetchDraft(token: string): Observable<GoogleRegistrationDraft> {
    const params = new HttpParams().set('token', token);
    return this.http.get<GoogleRegistrationDraft>(
      `${environment.apiUrl}/auth/google/registration-draft`,
      { params },
    );
  }
}
