import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { SkillLevel } from '../models/enums';

export interface Skill {
  id: number;
  name: string;
  category?: string;
}

export interface UserSkillDTO {
  id: number;
  skillId: number;
  skillName: string;
  skillCategory?: string;
  level: SkillLevel;
  yearsExperience: number;
  fromCvExtraction: boolean;
}

export interface UserSkillRequest {
  skillName: string;
  category?: string;
  level: SkillLevel;
  yearsExperience?: number;
}

@Injectable({ providedIn: 'root' })
export class UserSkillService {
  private readonly http = inject(HttpClient);
  private readonly api = environment.apiUrl;

  /** GET /api/me/skills */
  mySkills(): Observable<UserSkillDTO[]> {
    return this.http.get<UserSkillDTO[]>(`${this.api}/me/skills`);
  }

  /** POST /api/me/skills */
  add(req: UserSkillRequest): Observable<UserSkillDTO> {
    return this.http.post<UserSkillDTO>(`${this.api}/me/skills`, req);
  }

  /** PUT /api/me/skills/{id} */
  update(userSkillId: number, req: UserSkillRequest): Observable<UserSkillDTO> {
    return this.http.put<UserSkillDTO>(`${this.api}/me/skills/${userSkillId}`, req);
  }

  /** DELETE /api/me/skills/{id} */
  remove(userSkillId: number): Observable<void> {
    return this.http.delete<void>(`${this.api}/me/skills/${userSkillId}`);
  }

  /** GET /api/skills?prefix=... (autocomplete) */
  autocomplete(prefix: string): Observable<Skill[]> {
    const params = new HttpParams().set('prefix', prefix);
    return this.http.get<Skill[]>(`${this.api}/skills`, { params });
  }

  /** POST /api/me/skills/extract-from-cv (multipart) — S-IA1. */
  extractFromCv(cv: File): Observable<ExtractionResult> {
    const fd = new FormData();
    fd.append('cv', cv);
    return this.http.post<ExtractionResult>(`${this.api}/me/skills/extract-from-cv`, fd);
  }

  /** GET /api/me/skills/gap — S-IA5. */
  skillsGap(): Observable<GapAnalysis> {
    return this.http.get<GapAnalysis>(`${this.api}/me/skills/gap`);
  }
}

export interface ExtractionResult {
  added: UserSkillDTO[];
  skipped: string[];
  mockMode: boolean;
}

export interface GapItem {
  skill: string;
  category?: string;
  frequency: number;
  percentage: number;
  recommendations: string[];
  estimatedLearningTime?: string;
}

export interface GapAnalysis {
  opportunitiesAnalyzed: number;
  summary: string;
  topGaps: GapItem[];
  mockMode: boolean;
}
