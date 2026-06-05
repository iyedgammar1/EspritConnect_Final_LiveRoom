import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService, Role } from '../../core/auth/auth.service';
import { ChatWidgetComponent } from '../../shared/chat-widget/chat-widget.component';

interface NavLeaf  { label: string; icon: string; route: string; roles?: Role[]; }
interface NavGroup { label: string; icon: string; roles?: Role[]; children: NavLeaf[]; }

@Component({
  selector: 'app-main-layout',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, ChatWidgetComponent],
  templateUrl: './main-layout.component.html',
  styleUrl: './main-layout.component.scss'
})
export class MainLayoutComponent implements OnInit {
  readonly auth   = inject(AuthService);
  private readonly router = inject(Router);

  /** true = chargé dans un iframe depuis le Social → masquer topbar + sidebar */
  embedded = signal(false);

  private readonly tree: NavGroup[] = [
    {
      label: 'Offres', icon: 'briefcase-fill',
      children: [
        { label: 'Toutes les offres',   icon: 'list-ul',          route: '/jobs' },
        { label: 'Comparateur',         icon: 'table',            route: '/compare' },
        { label: 'Publier une offre',   icon: 'plus-circle-fill', route: '/jobs/new',       roles: ['RECRUITER', 'ALUMNI', 'ADMIN'] },
        { label: 'Mes offres publiées', icon: 'megaphone-fill',   route: '/me/jobs-posted', roles: ['RECRUITER', 'ALUMNI', 'ADMIN'] },
      ]
    },
    {
      label: 'Candidat', icon: 'person-badge-fill',
      children: [
        { label: 'Mon profil',        icon: 'person-circle',          route: '/me/profile' },
        { label: 'Mes candidatures',  icon: 'file-earmark-text-fill', route: '/me/applications', roles: ['STUDENT', 'ALUMNI'] },
        { label: 'Mes favoris',       icon: 'bookmark-heart-fill',    route: '/me/bookmarks' },
        { label: 'Skills Gap (IA)',   icon: 'graph-up-arrow',         route: '/me/skills-gap',   roles: ['STUDENT', 'ALUMNI'] },
      ]
    },
    {
      label: 'Alumni', icon: 'mortarboard-fill',
      children: [
        { label: 'Recommandations',      icon: 'link-45deg',     route: '/alumni/referrals' },
        { label: 'Insights réseau (IA)', icon: 'graph-up-arrow', route: '/alumni/network-insights', roles: ['ALUMNI', 'ADMIN'] },
      ]
    },
    {
      label: 'Recruteur', icon: 'building-gear',
      roles: ['RECRUITER', 'ALUMNI', 'ADMIN'],
      children: [
        { label: 'Dashboard',         icon: 'speedometer2', route: '/recruiter/dashboard' },
        { label: 'Talent pool',       icon: 'star-fill',    route: '/recruiter/talent-pool' },
        { label: "Templates d'offres",icon: 'files',        route: '/recruiter/templates' },
      ]
    },
    {
      label: 'Administration', icon: 'shield-fill-check',
      roles: ['ADMIN', 'RECRUITER'],
      children: [
        { label: 'Entreprises', icon: 'building-fill', route: '/admin/companies' },
      ]
    },
  ];

  readonly visibleGroups = computed<NavGroup[]>(() => {
    const role = this.auth.role();
    const ok = (roles?: Role[]) => !roles || (role !== null && roles.includes(role));
    return this.tree
      .filter(g => ok(g.roles))
      .map(g => ({ ...g, children: g.children.filter(c => ok(c.roles)) }))
      .filter(g => g.children.length > 0);
  });

  rootOpen  = signal(true);
  openGroups = signal<Set<string>>(new Set(['Offres']));

  ngOnInit(): void {
    // Détection fiable : est-on dans un iframe (Social frontend) ?
    try { this.embedded.set(window.self !== window.top); } catch { this.embedded.set(true); }
  }

  toggleRoot():  void { this.rootOpen.update(v => !v); }
  toggleGroup(label: string): void {
    this.openGroups.update(s => {
      const ns = new Set(s);
      ns.has(label) ? ns.delete(label) : ns.add(label);
      return ns;
    });
  }
  isGroupOpen(label: string): boolean { return this.openGroups().has(label); }

  logout(): void { this.auth.logout(); this.router.navigate(['/login']); }
}
