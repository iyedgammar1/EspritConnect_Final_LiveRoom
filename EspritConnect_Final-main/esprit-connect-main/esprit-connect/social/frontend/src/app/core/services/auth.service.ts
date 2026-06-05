import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { BehaviorSubject, Observable, tap } from 'rxjs';
import { AuthResponse, LoginRequest, RegisterRequest } from '../models/auth.model';
import { Router } from '@angular/router';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly API = 'http://localhost:8082/api/auth';
  private readonly TOKEN_KEY = 'esp_token';
  private readonly USER_KEY = 'esp_user';

  private currentUserSubject = new BehaviorSubject<AuthResponse | null>(
    this.loadUser()
  );
  currentUser$ = this.currentUserSubject.asObservable();

  constructor(private http: HttpClient, private router: Router) {}

  login(req: LoginRequest): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.API}/login`, req).pipe(
      tap(res => this.saveSession(res))
    );
  }

  register(req: RegisterRequest): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.API}/register`, req).pipe(
      tap(res => this.saveSession(res))
    );
  }

  logout(): void {
    this.clearStoredSession();
    this.currentUserSubject.next(null);
    // SSO: redirige vers le login centralise et signale a l'auth de vider sa session
    window.location.href = 'http://localhost:4200/?logout=1';
  }

  getToken(): string | null {
    const currentToken = this.currentUserSubject.value?.token;
    if (currentToken) {
      return currentToken;
    }
    const restored = this.loadUser();
    if (restored) {
      this.currentUserSubject.next(restored);
      return restored.token;
    }
    return this.readStoredValue([
      this.TOKEN_KEY,
      'event_token',
      'esprit_access_token',
      'ec_access'
    ]);
  }

  isLoggedIn(): boolean {
    return !!this.ensureCurrentUser();
  }

  isAdmin(): boolean {
    if (this.ensureCurrentUser()?.role === 'ADMIN') return true;
    // Fallback: decode role from JWT (SSO depuis esprit-connect-auth)
    const token = this.getToken();
    if (!token) return false;
    try {
      const payload = JSON.parse(atob(token.split('.')[1]));
      return payload?.role === 'ADMIN';
    } catch { return false; }
  }

  patchCurrentUser(patch: Partial<AuthResponse>): void {
    const current = this.currentUserSubject.value;
    if (!current) return;
    const updated = { ...current, ...patch };
    this.writeStoredValue(this.USER_KEY, JSON.stringify(updated));
    this.currentUserSubject.next(updated);
  }

  getCurrentUser(): AuthResponse | null {
    return this.ensureCurrentUser();
  }

  completeSsoLogin(token: string, userData?: unknown): void {
    const normalizedUser = this.normalizeSsoUser(token, userData);
    if (normalizedUser) {
      this.writeStoredValue(this.TOKEN_KEY, token);
      this.writeStoredValue(this.USER_KEY, JSON.stringify(normalizedUser));
      this.currentUserSubject.next(normalizedUser);
      return;
    }
    this.clearStoredSession();
    this.currentUserSubject.next(null);
  }

  private saveSession(res: AuthResponse): void {
    this.writeStoredValue(this.TOKEN_KEY, res.token);
    this.writeStoredValue(this.USER_KEY, JSON.stringify(res));
    this.currentUserSubject.next(res);
  }

  private loadUser(): AuthResponse | null {
    const storedSessions = this.loadStoredSessions();
    for (const stored of storedSessions) {
      try {
        const parsed = stored.rawUser ? JSON.parse(stored.rawUser) : undefined;
        const normalizedUser = this.normalizeSsoUser(stored.token, parsed);
        if (normalizedUser) {
          this.syncCanonicalSession(stored.token, JSON.stringify(normalizedUser));
          return normalizedUser;
        }
      } catch {
        const normalizedUser = this.normalizeSsoUser(stored.token);
        if (normalizedUser) {
          this.syncCanonicalSession(stored.token, JSON.stringify(normalizedUser));
          return normalizedUser;
        }
      }

      this.removeStoredValue(stored.tokenKey);
      this.removeStoredValue(stored.userKey);
    }

    return null;
  }

  private loadStoredSessions(): Array<{ token: string; rawUser?: string; tokenKey: string; userKey: string }> {
    const sessions: Array<{ token: string; rawUser?: string; tokenKey: string; userKey: string }> = [];
    const pairs = [
      { tokenKey: this.TOKEN_KEY, userKey: this.USER_KEY },
      { tokenKey: 'event_token', userKey: 'event_user' },
      { tokenKey: 'esprit_access_token', userKey: 'esprit_session_user' },
      { tokenKey: 'ec_access', userKey: 'ec_user' }
    ];

    for (const pair of pairs) {
      const sessionToken = sessionStorage.getItem(pair.tokenKey);
      const sessionUser = sessionStorage.getItem(pair.userKey);
      if (sessionToken) {
        sessions.push({
          token: sessionToken,
          rawUser: sessionUser ?? undefined,
          tokenKey: pair.tokenKey,
          userKey: pair.userKey
        });
      }

      const localToken = localStorage.getItem(pair.tokenKey);
      const localUser = localStorage.getItem(pair.userKey);
      if (localToken) {
        sessionStorage.setItem(pair.tokenKey, localToken);
        if (localUser) {
          sessionStorage.setItem(pair.userKey, localUser);
        }
        if (!sessions.some(item => item.token === localToken)) {
          sessions.push({
            token: localToken,
            rawUser: localUser ?? undefined,
            tokenKey: pair.tokenKey,
            userKey: pair.userKey
          });
        }
      }
    }

    return sessions;
  }

  private ensureCurrentUser(): AuthResponse | null {
    const current = this.currentUserSubject.value;
    if (current) {
      return current;
    }
    const restored = this.loadUser();
    if (restored) {
      this.currentUserSubject.next(restored);
    }
    return restored;
  }

  private syncCanonicalSession(token: string, rawUser?: string): void {
    sessionStorage.setItem(this.TOKEN_KEY, token);
    localStorage.setItem(this.TOKEN_KEY, token);
    if (rawUser) {
      sessionStorage.setItem(this.USER_KEY, rawUser);
      localStorage.setItem(this.USER_KEY, rawUser);
    }
  }

  private readStoredValue(keys: string[]): string | null {
    for (const key of keys) {
      const value = sessionStorage.getItem(key) || localStorage.getItem(key);
      if (value) {
        return value;
      }
    }
    return null;
  }

  private writeStoredValue(key: string, value: string): void {
    sessionStorage.setItem(key, value);
    localStorage.setItem(key, value);
  }

  private removeStoredValue(key: string): void {
    sessionStorage.removeItem(key);
    localStorage.removeItem(key);
  }

  private clearStoredSession(): void {
    this.removeStoredValue(this.TOKEN_KEY);
    this.removeStoredValue(this.USER_KEY);
  }

  private normalizeSsoUser(token: string, userData?: unknown): AuthResponse | null {
    const payload = this.decodeTokenPayload(token);
    const source = this.unwrapUser(userData);
    const userId = Number(source?.['userId'] ?? source?.['id'] ?? payload?.['userId'] ?? payload?.['id'] ?? 0);
    const email = String(source?.['email'] ?? payload?.['sub'] ?? payload?.['email'] ?? '');
    const role = this.normalizeRole(String(source?.['role'] ?? payload?.['role'] ?? 'STUDENT'));
    const firstName = String(source?.['firstName'] ?? '').trim();
    const lastName = String(source?.['lastName'] ?? '').trim();
    const fullName = String(
      source?.['fullName']
      ?? source?.['name']
      ?? source?.['displayName']
      ?? [firstName, lastName].filter(Boolean).join(' ')
      ?? ''
    ).trim() || email;

    if (!token || !userId || !email) {
      return null;
    }

    return {
      token,
      type: String(source?.['type'] ?? source?.['tokenType'] ?? 'Bearer'),
      userId,
      fullName,
      email,
      role
    };
  }

  private unwrapUser(value: unknown): Record<string, unknown> | null {
    if (!value || typeof value !== 'object') {
      return null;
    }
    const candidate = value as Record<string, unknown>;
    const nested = candidate['user'];
    return nested && typeof nested === 'object'
      ? nested as Record<string, unknown>
      : candidate;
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

  private normalizeRole(rawRole: string): AuthResponse['role'] {
    const role = rawRole.replace(/^ROLE_/i, '').toUpperCase();
    if (['ADMIN', 'STUDENT', 'ALUMNI', 'RECRUITER'].includes(role)) {
      return role as AuthResponse['role'];
    }
    return 'STUDENT';
  }
}
