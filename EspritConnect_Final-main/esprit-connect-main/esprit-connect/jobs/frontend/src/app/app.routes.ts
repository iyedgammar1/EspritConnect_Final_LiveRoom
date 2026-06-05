import { Routes } from '@angular/router';
import { MainLayoutComponent } from './layout/main-layout/main-layout.component';
import { authGuard, roleGuard } from './core/auth/guards';

export const routes: Routes = [
  {
    path: 'sso',
    loadComponent: () => import('./features/sso/sso.component').then(m => m.SsoComponent),
  },
  {
    path: '',
    component: MainLayoutComponent,
    canActivate: [authGuard],
    children: [
      { path: '', redirectTo: 'jobs', pathMatch: 'full' },

      // ====== Jobs / opportunities ======
      {
        path: 'jobs',
        loadComponent: () => import('./modules/opportunities/frontoffice/opportunities-list/opportunities-list.component')
          .then(m => m.OpportunitiesListComponent)
      },
      {
        path: 'jobs/new',
        canActivate: [roleGuard('RECRUITER', 'ALUMNI', 'ADMIN')],
        loadComponent: () => import('./modules/opportunities/frontoffice/opportunity-form/opportunity-form.component')
          .then(m => m.OpportunityFormComponent)
      },
      {
        path: 'jobs/:id',
        loadComponent: () => import('./modules/opportunities/frontoffice/opportunity-detail/opportunity-detail.component')
          .then(m => m.OpportunityDetailComponent)
      },
      {
        path: 'jobs/:id/edit',
        canActivate: [roleGuard('RECRUITER', 'ALUMNI', 'ADMIN')],
        loadComponent: () => import('./modules/opportunities/frontoffice/opportunity-form/opportunity-form.component')
          .then(m => m.OpportunityFormComponent)
      },
      {
        path: 'jobs/:id/apply',
        canActivate: [roleGuard('STUDENT', 'ALUMNI')],
        loadComponent: () => import('./modules/opportunities/frontoffice/apply-form/apply-form.component')
          .then(m => m.ApplyFormComponent)
      },
      {
        path: 'jobs/:id/applications',
        canActivate: [roleGuard('RECRUITER', 'ALUMNI', 'ADMIN')],
        loadComponent: () => import('./modules/opportunities/frontoffice/applications-received/applications-received.component')
          .then(m => m.ApplicationsReceivedComponent)
      },

      // ====== "Me" routes (user-centric) ======
      {
        path: 'me/applications',
        canActivate: [roleGuard('STUDENT', 'ALUMNI')],
        loadComponent: () => import('./modules/opportunities/frontoffice/my-applications/my-applications.component')
          .then(m => m.MyApplicationsComponent)
      },
      {
        path: 'me/bookmarks',
        loadComponent: () => import('./modules/opportunities/frontoffice/my-bookmarks/my-bookmarks.component')
          .then(m => m.MyBookmarksComponent)
      },
      {
        path: 'me/profile',
        loadComponent: () => import('./modules/opportunities/frontoffice/profile/profile.component')
          .then(m => m.ProfileComponent)
      },
      {
        path: 'me/skills-gap',
        canActivate: [roleGuard('STUDENT', 'ALUMNI')],
        loadComponent: () => import('./modules/opportunities/frontoffice/skills-gap/skills-gap.component')
          .then(m => m.SkillsGapComponent)
      },
      {
        path: 'compare',
        loadComponent: () => import('./modules/opportunities/frontoffice/opportunity-comparator/opportunity-comparator.component')
          .then(m => m.OpportunityComparatorComponent)
      },
      {
        path: 'me/jobs-posted',
        canActivate: [roleGuard('RECRUITER', 'ALUMNI', 'ADMIN')],
        loadComponent: () => import('./modules/opportunities/frontoffice/my-posted-opportunities/my-posted-opportunities.component')
          .then(m => m.MyPostedOpportunitiesComponent)
      },

      // ====== Alumni (Phase D) ======
      {
        path: 'alumni/referrals',
        loadComponent: () => import('./modules/opportunities/frontoffice/referrals/referrals.component')
          .then(m => m.ReferralsComponent)
      },
      {
        path: 'alumni/network-insights',
        canActivate: [roleGuard('ALUMNI', 'ADMIN')],
        loadComponent: () => import('./modules/opportunities/frontoffice/network-insights/network-insights.component')
          .then(m => m.NetworkInsightsComponent)
      },

      // ====== Recruteur (Phase C) ======
      {
        path: 'recruiter/dashboard',
        canActivate: [roleGuard('RECRUITER', 'ALUMNI', 'ADMIN')],
        loadComponent: () => import('./modules/opportunities/backoffice/recruiter-dashboard/recruiter-dashboard.component')
          .then(m => m.RecruiterDashboardComponent)
      },
      {
        path: 'recruiter/talent-pool',
        canActivate: [roleGuard('RECRUITER', 'ALUMNI', 'ADMIN')],
        loadComponent: () => import('./modules/opportunities/backoffice/talent-pool/talent-pool.component')
          .then(m => m.TalentPoolComponent)
      },
      {
        path: 'recruiter/templates',
        canActivate: [roleGuard('RECRUITER', 'ALUMNI', 'ADMIN')],
        loadComponent: () => import('./modules/opportunities/backoffice/offer-templates/offer-templates.component')
          .then(m => m.OfferTemplatesComponent)
      },

      // ====== Admin BackOffice ======
      {
        path: 'admin/companies',
        canActivate: [roleGuard('ADMIN', 'RECRUITER')],
        loadComponent: () => import('./modules/opportunities/backoffice/companies-management/companies-management.component')
          .then(m => m.CompaniesManagementComponent)
      },
      {
        path: 'admin/companies/new',
        canActivate: [roleGuard('ADMIN', 'RECRUITER')],
        loadComponent: () => import('./modules/opportunities/backoffice/company-form/company-form.component')
          .then(m => m.CompanyFormComponent)
      },
      {
        path: 'admin/companies/:id/edit',
        canActivate: [roleGuard('ADMIN', 'RECRUITER')],
        loadComponent: () => import('./modules/opportunities/backoffice/company-form/company-form.component')
          .then(m => m.CompanyFormComponent)
      },

    ]
  },
  { path: '**', redirectTo: 'jobs' }
];
