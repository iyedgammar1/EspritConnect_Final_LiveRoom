import { Component, ElementRef, ViewChild, inject, OnInit, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, ActivatedRoute } from '@angular/router';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { AuthService } from '../../core/services/auth.service';

export interface JobsNavLeaf  { label: string; icon: string; route: string; roles?: string[]; }
export interface JobsNavGroup { label: string; icon: string; children: JobsNavLeaf[]; roles?: string[]; }

@Component({
  selector: 'app-jobs-layout',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './jobs-layout.component.html',
  styleUrl: './jobs-layout.component.scss'
})
export class JobsLayoutComponent implements OnInit {
  auth           = inject(AuthService);
  private san    = inject(DomSanitizer);
  private route  = inject(ActivatedRoute);

  safeUrl          = signal<SafeResourceUrl>('about:blank');
  activeJobsRoute  = signal('/jobs');
  openMenus: Record<string, boolean> = { 'jobs': true, 'offres': true };

  private ssoReady = false;

  @ViewChild('jobsIframe') jobsIframe?: ElementRef<HTMLIFrameElement>;
  coachOpen = signal(false);

  /** Arbre complet — miroir exact du main-layout.component.ts du module Jobs */
  private readonly fullTree: JobsNavGroup[] = [
    {
      label: 'OFFRES', icon: 'briefcase-fill',
      children: [
        { label: 'Toutes les offres',   icon: 'list-ul',          route: '/jobs'            },
        { label: 'Comparateur',         icon: 'table',            route: '/compare'         },
        { label: 'Publier une offre',   icon: 'plus-circle-fill', route: '/jobs/new',        roles: ['RECRUITER','ALUMNI','ADMIN'] },
        { label: 'Mes offres publiées', icon: 'megaphone-fill',   route: '/me/jobs-posted',  roles: ['RECRUITER','ALUMNI','ADMIN'] },
      ]
    },
    {
      label: 'CANDIDAT', icon: 'person-badge-fill',
      children: [
        { label: 'Mon profil',        icon: 'person-circle',          route: '/me/profile'      },
        { label: 'Mes candidatures',  icon: 'file-earmark-text-fill', route: '/me/applications', roles: ['STUDENT','ALUMNI'] },
        { label: 'Mes favoris',       icon: 'bookmark-heart-fill',    route: '/me/bookmarks'    },
        { label: 'Skills Gap (IA)',   icon: 'graph-up-arrow',         route: '/me/skills-gap',   roles: ['STUDENT','ALUMNI'] },
      ]
    },
    {
      label: 'ALUMNI', icon: 'mortarboard-fill',
      children: [
        { label: 'Recommandations',      icon: 'link-45deg',     route: '/alumni/referrals'        },
        { label: 'Insights réseau (IA)', icon: 'graph-up-arrow', route: '/alumni/network-insights', roles: ['ALUMNI','ADMIN'] },
      ]
    },
    {
      label: 'RECRUTEUR', icon: 'building-gear',
      roles: ['RECRUITER','ALUMNI','ADMIN'],
      children: [
        { label: 'Dashboard',          icon: 'speedometer2', route: '/recruiter/dashboard'    },
        { label: 'Talent pool',        icon: 'star-fill',    route: '/recruiter/talent-pool'  },
        { label: "Templates d'offres", icon: 'files',        route: '/recruiter/templates'    },
      ]
    },
    {
      label: 'ADMINISTRATION', icon: 'shield-fill-check',
      roles: ['ADMIN','RECRUITER'],
      children: [
        { label: 'Entreprises', icon: 'building-fill', route: '/admin/companies' },
      ]
    },
  ];

  /** Arbre filtré selon le rôle de l'utilisateur connecté */
  readonly tree = computed<JobsNavGroup[]>(() => {
    const role = this.auth.getCurrentUser()?.role ?? '';
    const ok = (roles?: string[]) => !roles || roles.includes(role);
    return this.fullTree
      .filter(g => ok(g.roles))
      .map(g => ({ ...g, children: g.children.filter(c => ok(c.roles)) }))
      .filter(g => g.children.length > 0);
  });

  ngOnInit(): void {
    this.route.queryParams.subscribe(params => {
      const jobsRoute = params['route'] ?? '/jobs';
      this.goTo(jobsRoute);
    });
  }

  /** Navigue l'iframe vers une route du module Jobs */
  goTo(jobsRoute: string): void {
    this.activeJobsRoute.set(jobsRoute);
    let url: string;

    if (!this.ssoReady) {
      this.ssoReady = true;
      const sso = this.ssoParams();
      url = `http://localhost:4205/sso?${sso}&embedded=true&returnUrl=${encodeURIComponent(jobsRoute)}`;
    } else {
      url = `http://localhost:4205${jobsRoute}?embedded=true`;
    }

    this.safeUrl.set(this.san.bypassSecurityTrustResourceUrl(url));
  }

  toggleMenu(key: string): void {
    this.openMenus[key] = !this.openMenus[key];
  }

  openResources(): void {
    const p = this.ssoParams();
    window.location.href = `http://localhost:4203/?${p}`;
  }

  openEvents(path = '/events'): void {
    const p = this.ssoParams();
    window.location.href = `http://localhost:4204${path}?${p}`;
  }

  logout(): void { this.auth.logout(); }

  toggleCoachIA(): void {
    this.coachOpen.update(v => !v);
    this.jobsIframe?.nativeElement?.contentWindow?.postMessage(
      { type: 'esprit-coach-toggle' }, '*'
    );
  }

  private ssoParams(): string {
    const token = this.auth.getToken() ?? '';
    const u     = this.auth.getCurrentUser();
    return new URLSearchParams({
      token,
      role:     u?.role     ?? '',
      email:    u?.email    ?? '',
      fullName: u?.fullName ?? '',
      userId:   String(u?.userId ?? ''),
      user: JSON.stringify({ id: String(u?.userId ?? ''), userId: String(u?.userId ?? ''),
                             role: u?.role ?? '', email: u?.email ?? '', fullName: u?.fullName ?? '' })
    }).toString();
  }
}
