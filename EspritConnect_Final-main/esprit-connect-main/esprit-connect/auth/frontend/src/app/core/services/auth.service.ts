import { HttpBackend, HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import {
  Observable,
  catchError,
  finalize,
  map,
  shareReplay,
  tap,
  throwError,
} from 'rxjs';
import { environment } from '../../../environments/environment';
import type { RoleName, UserAdmin } from '../models/user-admin.model';

const LS_ACCESS = 'ec_access';
const LS_REFRESH = 'ec_refresh';
const LS_USER = 'ec_user';

export interface LoginResponse {
  tokenType: string;
  accessToken: string;
  refreshToken: string;
  expiresInMs: number;
  user: UserAdmin;
}

export interface TokenResponse {
  tokenType: string;
  accessToken: string;
  expiresInMs: number;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private httpBackend = inject(HttpBackend);
  /** POST /refresh sans intercepteur pour éviter une boucle 401 */
  private rawHttp = new HttpClient(this.httpBackend);
  private router = inject(Router);

  private userSignal = signal<UserAdmin | null>(this.readUserFromStorage());
  readonly user = this.userSignal.asReadonly();

  private refreshPipeline$: Observable<string> | null = null;

  loggedIn(): boolean {
    return !!this.getAccessToken() && !!this.userSignal();
  }

  isAdmin(): boolean {
    return this.userSignal()?.role === 'ADMIN';
  }

  login(credentials: { email: string; password: string }): Observable<LoginResponse> {
    return this.http
      .post<LoginResponse>(`${environment.apiUrl}/auth/login`, credentials)
      .pipe(tap((res) => this.persistSession(res)));
  }

  register(body: {
    email: string;
    password?: string;
    linkedInProviderId?: string;
    firstName: string;
    lastName: string;
    role: string;
    studentId?: string;
    dateOfBirth?: string;
    fieldOfStudy?: string;
    institution?: string;
    additionalDegrees?: string;
    location?: string;
    willingHelp?: string;
    seekingHelp?: string;
    cardVerificationToken?: string;
    detectedAcademicYear?: string;
    cardVerificationType?: 'student' | 'alumni';
    avatarUrl?: string;
    promo?: string;
    passwordRef?: string;
  }): Observable<UserAdmin> {
    return this.http.post<UserAdmin>(`${environment.apiUrl}/auth/register`, body);
  }

  forgotPassword(email: string): Observable<{ message: string; maskedEmail: string }> {
    return this.http.post<{ message: string; maskedEmail: string }>(
      `${environment.apiUrl}/auth/forgot-password`,
      { email },
    );
  }

  verifyResetCode(email: string, code: string): Observable<{ message: string; resetToken: string }> {
    return this.http.post<{ message: string; resetToken: string }>(
      `${environment.apiUrl}/auth/verify-reset-code`,
      { email, code },
    );
  }

  resetPassword(email: string, resetToken: string, newPassword: string): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(
      `${environment.apiUrl}/auth/reset-password`,
      { email, resetToken, newPassword },
    );
  }

  /** Called after LinkedIn OAuth callback to persist the session */
  persistLinkedInSession(data: { token: string; expiresIn: number; user: UserAdmin }): void {
    localStorage.setItem(LS_ACCESS, data.token);
    localStorage.setItem(LS_REFRESH, data.token);
    localStorage.setItem(LS_USER, JSON.stringify(data.user));
    this.userSignal.set(data.user);
  }

  verifyEmail(token: string): Observable<{ message: string; timestamp: string }> {
    return this.http.post<{ message: string; timestamp: string }>(
      `${environment.apiUrl}/auth/verify-email`,
      { token },
    );
  }

  verifyRegistrationEmail(token: string): Observable<{ email: string; message: string }> {
    return this.http.post<{ email: string; message: string }>(
      `${environment.apiUrl}/auth/verify-registration-email`,
      { token },
    );
  }

  requestRegistrationEmail(body: {
    email: string; firstName: string; lastName: string; role: string; password?: string;
    dateOfBirth?: string; institution?: string; promo?: string; profilePhotoUrl?: string;
  }): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(
      `${environment.apiUrl}/auth/request-registration-email`, body,
    );
  }

  retrieveRegistrationDraft(token: string): Observable<{
    email: string; firstName: string; lastName: string; role: string;
    dateOfBirth: string; institution: string; promo: string; profilePhotoUrl: string;
    passwordRef?: string;
  }> {
    return this.http.get<any>(
      `${environment.apiUrl}/auth/retrieve-registration-draft`,
      { params: { token } },
    );
  }

  logout(): void {
    localStorage.removeItem(LS_ACCESS);
    localStorage.removeItem(LS_REFRESH);
    localStorage.removeItem(LS_USER);
    this.userSignal.set(null);
    this.router.navigate(['/']);
  }

  getAccessToken(): string | null {
    return localStorage.getItem(LS_ACCESS);
  }

  getRefreshToken(): string | null {
    return localStorage.getItem(LS_REFRESH);
  }

  /** Un seul refresh partagé si plusieurs requêtes reçoivent 401 en parallèle */
  refreshAccessToken(): Observable<string> {
    const rt = this.getRefreshToken();
    if (!rt) {
      return throwError(() => new Error('Pas de refresh token'));
    }
    if (!this.refreshPipeline$) {
      this.refreshPipeline$ = this.rawHttp
        .post<TokenResponse>(`${environment.apiUrl}/auth/refresh`, { refreshToken: rt })
        .pipe(
          tap((res) => localStorage.setItem(LS_ACCESS, res.accessToken)),
          map((res) => res.accessToken),
          catchError((err) => {
            this.logout();
            return throwError(() => err);
          }),
          finalize(() => {
            this.refreshPipeline$ = null;
          }),
          shareReplay({ bufferSize: 1, refCount: true }),
        );
    }
    return this.refreshPipeline$;
  }

  syncUserFromLoginResponse(res: LoginResponse): void {
    this.persistSession(res);
  }

  private persistSession(res: LoginResponse): void {
    localStorage.setItem(LS_ACCESS, res.accessToken);
    localStorage.setItem(LS_REFRESH, res.refreshToken);
    localStorage.setItem(LS_USER, JSON.stringify(res.user));
    this.userSignal.set(res.user);
  }

  private readUserFromStorage(): UserAdmin | null {
    const raw = localStorage.getItem(LS_USER);
    if (raw) {
      try {
        return JSON.parse(raw) as UserAdmin;
      } catch {
        localStorage.removeItem(LS_USER);
      }
    }

    const token = localStorage.getItem(LS_ACCESS);
    const fallback = token ? this.readUserFromToken(token) : null;
    if (fallback) {
      localStorage.setItem(LS_USER, JSON.stringify(fallback));
    }
    return fallback;
  }

  private readUserFromToken(token: string): UserAdmin | null {
    const claims = this.decodeTokenPayload(token);
    const id = Number(claims?.['userId'] ?? claims?.['id'] ?? 0);
    const email = String(claims?.['sub'] ?? claims?.['email'] ?? '').trim();
    if (!id || !email) {
      return null;
    }

    return {
      id,
      email,
      status: 'ACTIVE',
      emailVerified: true,
      role: this.normalizeRoleName(claims?.['role']),
      firstName: email.split('@')[0] || email,
      lastName: '',
      createdAt: '',
      lastLogin: null,
      studentId: null,
      dateOfBirth: null,
      fieldOfStudy: null,
      institution: null,
      additionalDegrees: null,
      avatarUrl: null,
      location: null,
      willingHelp: null,
      seekingHelp: null,
      promo: null,
    };
  }

  private normalizeRoleName(raw: unknown): RoleName {
    const role = String(raw ?? 'STUDENT').replace(/^ROLE_/i, '').toUpperCase();
    const allowed: RoleName[] = ['STUDENT', 'TEACHER_STAFF', 'ALUMNI', 'RECRUITER', 'ADMIN'];
    return allowed.includes(role as RoleName) ? role as RoleName : 'STUDENT';
  }

  private decodeTokenPayload(token: string): Record<string, unknown> | null {
    try {
      const payload = token.split('.')[1];
      if (!payload) {
        return null;
      }
      const normalized = payload.replace(/-/g, '+').replace(/_/g, '/');
      const padded = normalized.padEnd(normalized.length + (4 - normalized.length % 4) % 4, '=');
      return JSON.parse(atob(padded));
    } catch {
      return null;
    }
  }
}
