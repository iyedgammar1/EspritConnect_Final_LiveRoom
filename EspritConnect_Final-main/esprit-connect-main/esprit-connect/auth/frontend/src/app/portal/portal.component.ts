import { Component, inject, OnInit, signal } from '@angular/core';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { AuthService } from '../core/services/auth.service';

interface PortalModule {
  id: string;
  label: string;
  icon: string;
  buildUrl: (ssoParams: string) => string;
}

@Component({
  selector: 'app-portal',
  templateUrl: './portal.component.html',
  styleUrl: './portal.component.scss',
  standalone: true,
})
export class PortalComponent implements OnInit {
  private auth      = inject(AuthService);
  private sanitizer = inject(DomSanitizer);

  activeId  = signal('social');
  iframeUrl = signal<SafeResourceUrl>('about:blank');

  readonly modules: PortalModule[] = [
    {
      id: 'social',
      label: 'Réseau Social',
      icon: 'social',
      buildUrl: (p) => `http://localhost:4201/sso?${p}&returnUrl=/home`,
    },
    {
      id: 'monitoring',
      label: 'Chat & Monitoring',
      icon: 'chat',
      buildUrl: (p) => `http://localhost:4202?${p}`,
    },
    {
      id: 'resources',
      label: 'Ressources',
      icon: 'book',
      buildUrl: (p) => `http://localhost:4203/?${p}`,
    },
    {
      id: 'events',
      label: 'Événements',
      icon: 'event',
      buildUrl: () => `http://localhost:4204/events`,
    },
    {
      id: 'jobs',
      label: "Offres d'Emploi",
      icon: 'work',
      buildUrl: (p) => `http://localhost:4205/sso?${p}`,
    },
  ];

  ngOnInit(): void {
    this.navigate('social');
  }

  navigate(id: string): void {
    this.activeId.set(id);
    const mod = this.modules.find(m => m.id === id);
    if (!mod) return;
    const url = mod.buildUrl(this.ssoParams());
    this.iframeUrl.set(this.sanitizer.bypassSecurityTrustResourceUrl(url));
  }

  logout(): void {
    this.auth.logout();
  }

  get displayName(): string {
    const u = this.auth.user();
    return [u?.firstName, u?.lastName].filter(Boolean).join(' ') || u?.email || '';
  }

  get roleLabel(): string {
    const map: Record<string, string> = {
      STUDENT: 'Étudiant', ALUMNI: 'Alumni', RECRUITER: 'Recruteur',
      ADMIN: 'Administrateur', TEACHER_STAFF: 'Enseignant',
    };
    return map[this.auth.user()?.role ?? ''] ?? '';
  }

  get initials(): string {
    const u = this.auth.user();
    const f = u?.firstName?.[0] ?? '';
    const l = u?.lastName?.[0] ?? '';
    return (f + l).toUpperCase() || (u?.email?.[0] ?? '?').toUpperCase();
  }

  private ssoParams(): string {
    const token    = this.auth.getAccessToken() ?? '';
    const u        = this.auth.user();
    const role     = u?.role ?? 'STUDENT';
    const email    = u?.email ?? '';
    const fullName = [u?.firstName, u?.lastName].filter(Boolean).join(' ') || email;
    const userId   = String(u?.id ?? '');
    return new URLSearchParams({
      token, role, email, fullName, userId,
      user: JSON.stringify({ id: userId, userId, role, email, fullName }),
    }).toString();
  }
}
