import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';

const TOKEN_KEY = 'ec_access';
const USER_KEY  = 'ec_user';

@Component({
  selector: 'app-sso',
  standalone: true,
  template: `<div style="display:flex;align-items:center;justify-content:center;height:100vh;font-family:system-ui">
    <p style="color:#64748b">Connexion en cours…</p>
  </div>`,
})
export class SsoComponent implements OnInit {
  constructor(private router: Router) {}

  ngOnInit(): void {
    const params    = new URLSearchParams(window.location.search);
    const token     = params.get('token');
    const role      = params.get('role')      ?? 'STUDENT';
    const email     = params.get('email')     ?? '';
    const fullName  = params.get('fullName')  ?? '';
    const userId    = params.get('userId')    ?? '0';
    const embedded  = params.get('embedded')  === 'true';
    const returnUrl = params.get('returnUrl') ?? '/jobs';

    if (token) {
      localStorage.setItem(TOKEN_KEY, token);
      const [firstName, ...rest] = fullName.split(' ');
      localStorage.setItem(USER_KEY, JSON.stringify({
        id: Number(userId), email, role,
        firstName: firstName || email.split('@')[0],
        lastName: rest.join(' ') || '',
        status: 'ACTIVE', emailVerified: true,
      }));
    }

    // Persiste le mode embedded pour toute la session Jobs
    if (embedded) {
      sessionStorage.setItem('jobs_embedded', 'true');
    }

    void this.router.navigateByUrl(returnUrl);
  }
}
