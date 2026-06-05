import { inject } from '@angular/core';
import { CanActivateFn } from '@angular/router';
import { AuthService, Role } from './auth.service';

export const authGuard: CanActivateFn = () => {
  if (inject(AuthService).isLoggedIn()) return true;
  // Redirige vers le frontend Auth central (port 4200)
  window.location.href = 'http://localhost:4200/login';
  return false;
};

export function roleGuard(...allowedRoles: Role[]): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    if (!auth.isLoggedIn()) {
      window.location.href = 'http://localhost:4200/login';
      return false;
    }
    if (!auth.hasRole(...allowedRoles)) {
      window.location.href = 'http://localhost:4205/jobs';
      return false;
    }
    return true;
  };
}
