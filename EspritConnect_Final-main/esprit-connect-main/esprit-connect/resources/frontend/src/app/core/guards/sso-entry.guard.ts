import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';

const AUTH_APP = 'http://localhost:4200/';
const RESOURCES_APP = 'http://localhost:4203';

export const ssoEntryGuard: CanActivateFn = (route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  const urlToken = route.queryParamMap.get('token');
  if (urlToken) {
    auth.initFromSso(
      urlToken,
      route.queryParamMap.get('role'),
      route.queryParamMap.get('email'),
      route.queryParamMap.get('fullName'),
      route.queryParamMap.get('userId'),
    );
  }

  const token = auth.getAccessToken();
  if (!token) {
    const returnUrl = `${RESOURCES_APP}${state.url}`;
    window.location.href = `${AUTH_APP}?returnUrl=${encodeURIComponent(returnUrl)}`;
    return false;
  }
  const role = auth.user()?.role ?? auth.decodeRoleFromToken();
  const target = role === 'ROLE_ADMIN' ? '/admin/resources' : '/user/resources';
  router.navigateByUrl(target);
  return false;
};
