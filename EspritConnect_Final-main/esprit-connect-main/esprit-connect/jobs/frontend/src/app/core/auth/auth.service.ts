import { Injectable, computed, signal } from '@angular/core';

export type Role = 'STUDENT' | 'ALUMNI' | 'RECRUITER' | 'ADMIN' | 'TEACHER_STAFF';

export interface CurrentUser {
  id: number;
  role: Role;
  displayName: string;
  email: string;
}

// Clés localStorage utilisées par le frontend Auth principal (port 4200)
const TOKEN_KEY = 'ec_access';
const USER_KEY  = 'ec_user';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly _user = signal<CurrentUser | null>(this.loadFromStorage());

  readonly user       = this._user.asReadonly();
  readonly isLoggedIn = computed(() => this._user() !== null);
  readonly role       = computed(() => this._user()?.role ?? null);
  readonly userId     = computed(() => this._user()?.id ?? null);

  getToken(): string | null {
    return localStorage.getItem(TOKEN_KEY);
  }

  logout(): void {
    // Redirige vers le frontend Auth pour déconnexion centralisée
    window.location.href = 'http://localhost:4200/?logout=1';
  }

  hasRole(...roles: Role[]): boolean {
    const r = this.role();
    return r !== null && roles.includes(r);
  }

  private loadFromStorage(): CurrentUser | null {
    try {
      const token = localStorage.getItem(TOKEN_KEY);
      const raw   = localStorage.getItem(USER_KEY);
      if (!token || !raw) return null;

      const ecUser = JSON.parse(raw);
      return {
        id:          ecUser.id,
        role:        ecUser.role as Role,
        email:       ecUser.email,
        displayName: `${ecUser.firstName ?? ''} ${ecUser.lastName ?? ''}`.trim() || ecUser.email
      };
    } catch {
      return null;
    }
  }
}
