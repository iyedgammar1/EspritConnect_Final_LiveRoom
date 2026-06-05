import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';

@Injectable({ providedIn: 'root' })
export class RecruiterService {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/recruiter`;

  // ===== R-M1 Dashboard =====
  dashboard(): Observable<any> { return this.http.get(`${this.base}/dashboard`); }
  // ===== R-M8 Stats par offre =====
  opportunityStats(id: number): Observable<any> { return this.http.get(`${this.base}/opportunities/${id}/stats`); }

  // ===== R-M3 Notes =====
  addNote(applicationId: number, content: string, tag?: string): Observable<any> {
    return this.http.post(`${this.base}/applications/${applicationId}/notes`, { content, tag });
  }
  listNotes(applicationId: number): Observable<any[]> {
    return this.http.get<any[]>(`${this.base}/applications/${applicationId}/notes`);
  }
  removeNote(noteId: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/notes/${noteId}`);
  }

  // ===== R-M4 Talent pool =====
  talentPoolList(): Observable<any[]> { return this.http.get<any[]>(`${this.base}/talent-pool`); }
  addToTalentPool(candidateId: number, comment?: string, tags?: string): Observable<any> {
    return this.http.post(`${this.base}/talent-pool/${candidateId}`, { comment, tags });
  }
  removeFromTalentPool(candidateId: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/talent-pool/${candidateId}`);
  }

  // ===== R-M5 Templates =====
  listTemplates(): Observable<any[]> { return this.http.get<any[]>(`${this.base}/templates`); }
  createTemplate(payload: any): Observable<any> { return this.http.post(`${this.base}/templates`, payload); }
  deleteTemplate(id: number): Observable<void> { return this.http.delete<void>(`${this.base}/templates/${id}`); }

  // ===== R-M6 Bulk =====
  bulkStatus(applicationIds: number[], status: string): Observable<any> {
    return this.http.patch(`${this.base}/applications/bulk-status`, { applicationIds, status });
  }

  // ===== R-M7 Interview =====
  proposeInterview(applicationId: number, payload: any): Observable<any> {
    return this.http.post(`${this.base}/applications/${applicationId}/interview`, payload);
  }
  getInterview(applicationId: number): Observable<any> {
    return this.http.get(`${this.base}/applications/${applicationId}/interview`);
  }

  // ===== R-IA1 a R-IA8 =====
  aiGenDescription(payload: any): Observable<any> { return this.http.post(`${this.base}/ai/generate-offer-description`, payload); }
  aiRank(applicationId: number): Observable<any> { return this.http.get(`${this.base}/ai/applications/${applicationId}/rank`); }
  aiCvSummary(applicationId: number): Observable<any> { return this.http.get(`${this.base}/ai/applications/${applicationId}/cv-summary`); }
  aiInterviewQuestions(applicationId: number): Observable<any> { return this.http.get(`${this.base}/ai/applications/${applicationId}/interview-questions`); }
  aiSuspicious(applicationId: number): Observable<any> { return this.http.get(`${this.base}/ai/applications/${applicationId}/suspicious`); }
  aiSalaryBenchmark(payload: any): Observable<any> { return this.http.post(`${this.base}/ai/salary-benchmark`, payload); }
  aiDuplicates(opportunityId: number): Observable<any> { return this.http.get(`${this.base}/ai/opportunities/${opportunityId}/duplicates`); }
  aiAutoTag(payload: any): Observable<any> { return this.http.post(`${this.base}/ai/auto-tag-offer`, payload); }
}
