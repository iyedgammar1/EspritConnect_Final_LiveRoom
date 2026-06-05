import { inject } from '@angular/core';
import { CanActivateFn } from '@angular/router';
import { AuthService } from '../services/auth.service';

const AUTH_APP = 'http://localhost:4200/';
const RESOURCES_APP = 'http://localhost:4203';

export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  if (auth.getAccessToken()) return true;
  const returnUrl = `${RESOURCES_APP}${state.url}`;
  window.location.href = `${AUTH_APP}?returnUrl=${encodeURIComponent(returnUrl)}`;
  return false;
};
