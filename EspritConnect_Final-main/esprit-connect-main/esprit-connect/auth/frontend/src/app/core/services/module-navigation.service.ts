import { Injectable, inject } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from './auth.service';

type ModuleTarget = 'social' | 'mentoring' | 'resources' | 'events';

@Injectable({ providedIn: 'root' })
export class ModuleNavigationService {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  goHome(): void {
    this.open('social');
  }

  open(module: ModuleTarget): void {
    const token = this.auth.getAccessToken();
    if (!token) {
      void this.router.navigate(['/login']);
      return;
    }

    const params = this.buildSessionParams(token);
    if (module === 'social') {
      params.set('returnUrl', '/home');
      window.location.href = `http://localhost:4201/sso?${params.toString()}`;
      return;
    }
    if (module === 'mentoring') {
      params.set('returnUrl', '/mentoring');
      window.location.href = `http://localhost:4201/sso?${params.toString()}`;
      return;
    }
    if (module === 'resources') {
      window.location.href = `http://localhost:4203/?${params.toString()}`;
      return;
    }

    window.location.href = `http://localhost:4204/events?${params.toString()}`;
  }

  openReturnUrl(rawReturnUrl: string): boolean {
    const token = this.auth.getAccessToken();
    if (!token) {
      return false;
    }

    const target = this.parseReturnUrl(rawReturnUrl);
    if (!target) {
      return false;
    }

    const params = this.buildSessionParams(token);
    if (this.isLocalPort(target, '4201')) {
      params.set('returnUrl', this.targetPath(target) || '/home');
      window.location.href = `http://localhost:4201/sso?${params.toString()}`;
      return true;
    }

    if (this.isLocalPort(target, '4203')) {
      window.location.href = `http://localhost:4203/?${params.toString()}`;
      return true;
    }

    if (this.isLocalPort(target, '4204')) {
      target.protocol = 'http:';
      target.hostname = 'localhost';
      if (!target.pathname || target.pathname === '/') {
        target.pathname = '/events';
      }
      params.forEach((value, key) => target.searchParams.set(key, value));
      window.location.href = target.toString();
      return true;
    }

    if (rawReturnUrl.startsWith('/') && !rawReturnUrl.startsWith('//')) {
      void this.router.navigateByUrl(rawReturnUrl);
      return true;
    }

    return false;
  }

  private buildSessionParams(token: string): URLSearchParams {
    const user = this.auth.user();
    const role = user?.role ?? 'STUDENT';
    const email = user?.email ?? '';
    const fullName = [user?.firstName, user?.lastName].filter(Boolean).join(' ') || email;
    const userId = String(user?.id ?? '');

    return new URLSearchParams({
      token,
      role,
      email,
      fullName,
      userId,
      user: JSON.stringify({ id: userId, userId, role, email, fullName }),
    });
  }

  private parseReturnUrl(rawReturnUrl: string): URL | null {
    try {
      return new URL(rawReturnUrl, window.location.origin);
    } catch {
      return null;
    }
  }

  private isLocalPort(url: URL, port: string): boolean {
    const host = url.hostname.toLowerCase();
    return (host === 'localhost' || host === '127.0.0.1') && url.port === port;
  }

  private targetPath(url: URL): string {
    return `${url.pathname}${url.search}${url.hash}`;
  }
}
