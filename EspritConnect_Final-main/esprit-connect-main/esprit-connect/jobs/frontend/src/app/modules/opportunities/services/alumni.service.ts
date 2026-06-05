import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';

@Injectable({ providedIn: 'root' })
export class AlumniService {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/alumni`;

  // ===== A-M3 Referrals =====
  createReferral(payload: { studentId: number; opportunityId: number; message?: string }): Observable<any> {
    return this.http.post(`${this.base}/referrals`, payload);
  }
  myReferrals(): Observable<any[]> { return this.http.get<any[]>(`${this.base}/referrals/my`); }
  referralsForMe(): Observable<any[]> { return this.http.get<any[]>(`${this.base}/referrals/for-me`); }
  deleteReferral(id: number): Observable<void> { return this.http.delete<void>(`${this.base}/referrals/${id}`); }

  // ===== A-M6 Testimonials =====
  createTestimonial(payload: any): Observable<any> { return this.http.post(`${this.base}/testimonials`, payload); }
  testimonialsForCompany(companyId: number): Observable<any[]> {
    return this.http.get<any[]>(`${this.base}/testimonials/company/${companyId}`);
  }
  testimonialStats(companyId: number): Observable<any> {
    return this.http.get(`${this.base}/testimonials/company/${companyId}/stats`);
  }

  // ===== A-IA2 Reco candidats =====
  aiReferCandidates(opportunityId: number): Observable<any> {
    return this.http.get(`${this.base}/ai/opportunities/${opportunityId}/refer-candidates`);
  }

  // ===== A-IA4 Insights reseau =====
  aiNetworkInsights(): Observable<any> { return this.http.get(`${this.base}/ai/network-insights`); }
}
