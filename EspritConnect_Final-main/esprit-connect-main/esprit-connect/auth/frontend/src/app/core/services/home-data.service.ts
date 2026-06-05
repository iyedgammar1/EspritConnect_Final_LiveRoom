import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface RecentJob {
  id: number;
  title: string;
  companyName: string;
  companyLogoUrl: string | null;
  location: string | null;
  type: string;
  contractType: string;
}

export interface RecentUser {
  id: number;
  firstName: string;
  lastName: string;
  avatarUrl: string | null;
}

@Injectable({ providedIn: 'root' })
export class HomeDataService {
  private readonly http = inject(HttpClient);

  getRecentJobs(): Observable<RecentJob[]> {
    return this.http.get<RecentJob[]>(
      `${environment.jobsApiUrl}/opportunities/public/recent?size=3`,
    );
  }

  getRecentUsers(): Observable<RecentUser[]> {
    return this.http.get<RecentUser[]>(`${environment.apiUrl}/users/public/recent`);
  }
}
