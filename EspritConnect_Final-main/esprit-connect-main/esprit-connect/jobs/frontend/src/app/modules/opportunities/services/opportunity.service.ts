import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, of, tap } from 'rxjs';
import { environment } from '../../../../environments/environment';
import {
  OpportunityCreateRequest,
  OpportunityDetailDTO,
  OpportunityListDTO,
  OpportunitySearchCriteria,
  Page
} from '../models/opportunity.model';

export interface MatchScoreDTO {
  score: number;
  matchingSkills: string[];
  missingSkills: string[];
  summary: string;
  mockMode: boolean;
}

@Injectable({ providedIn: 'root' })
export class OpportunityService {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/opportunities`;

  list(page = 0, size = 10): Observable<Page<OpportunityListDTO>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<Page<OpportunityListDTO>>(this.base, { params });
  }

  getById(id: number): Observable<OpportunityDetailDTO> {
    return this.http.get<OpportunityDetailDTO>(`${this.base}/${id}`);
  }

  search(criteria: OpportunitySearchCriteria, page = 0, size = 10): Observable<Page<OpportunityListDTO>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.post<Page<OpportunityListDTO>>(`${this.base}/search`, criteria, { params });
  }

  create(req: OpportunityCreateRequest): Observable<OpportunityDetailDTO> {
    return this.http.post<OpportunityDetailDTO>(this.base, req);
  }

  update(id: number, req: Partial<OpportunityCreateRequest>): Observable<OpportunityDetailDTO> {
    return this.http.put<OpportunityDetailDTO>(`${this.base}/${id}`, req);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/${id}`);
  }

  myOpportunities(page = 0, size = 10): Observable<Page<OpportunityListDTO>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<Page<OpportunityListDTO>>(`${this.base}/me/posted`, { params });
  }

  /**
   * S-IA2 : recupere le score de match pour une offre.
   * Cache local cote client (session) en plus du cache 30min cote serveur.
   */
  private readonly matchCache = new Map<number, MatchScoreDTO>();

  getMatchScore(opportunityId: number, force = false): Observable<MatchScoreDTO> {
    if (!force) {
      const cached = this.matchCache.get(opportunityId);
      if (cached) return of(cached);
    }
    return this.http.get<MatchScoreDTO>(`${this.base}/${opportunityId}/match`).pipe(
      tap(score => this.matchCache.set(opportunityId, score))
    );
  }

  clearMatchCache(): void { this.matchCache.clear(); }

  /** S-IA4 : genere une lettre de motivation IA pour l'utilisateur sur cette offre. */
  generateCoverLetter(opportunityId: number): Observable<CoverLetterResult> {
    return this.http.post<CoverLetterResult>(`${this.base}/${opportunityId}/generate-cover-letter`, {});
  }
}

export interface CoverLetterResult {
  coverLetter: string;
  mockMode: boolean;
}
