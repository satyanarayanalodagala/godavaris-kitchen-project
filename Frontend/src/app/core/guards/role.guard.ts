
import { inject } from '@angular/core';
import {
  CanActivateFn,
  Router
} from '@angular/router';

import { AuthService } from '../services/auth.service';

type SupportedRole =
  | 'CUSTOMER'
  | 'ADMIN'
  | 'MANAGER'
  | 'DELIVERY_PARTNER'
  | 'DELIVERY';

function normalizeRole(
  role: string | null | undefined
): string {
  return (role ?? '')
    .toUpperCase()
    .replace(/^ROLE_/, '')
    .trim();
}

function getDashboardRoute(role: string): string | null {
  switch (role as SupportedRole) {
    case 'ADMIN':
      return '/admin/dashboard';

    case 'MANAGER':
      return '/manager/dashboard';

    case 'DELIVERY_PARTNER':
    case 'DELIVERY':
      return '/delivery/dashboard';

    case 'CUSTOMER':
      return '/customer/dashboard';

    default:
      return null;
  }
}

function getLoginRoute(roles: string[]): string {
  const customerOnly =
    roles.length > 0 &&
    roles.every(role => role === 'CUSTOMER');

  return customerOnly
    ? '/login'
    : '/portal/login';
}

export const roleGuard = (
  allowedRoles: string[] = []
): CanActivateFn => {

  return (route, state) => {

    const authService = inject(AuthService);
    const router = inject(Router);

    const permittedRoles = allowedRoles
      .map(normalizeRole)
      .filter(Boolean);

    // 1. Check authentication
    if (!authService.isAuthenticated()) {
      return router.createUrlTree(
        [getLoginRoute(permittedRoles)],
        {
          queryParams: {
            returnUrl: state.url
          }
        }
      );
    }

    // 2. Get current user role
    const currentRole = normalizeRole(
      authService.role()
    );

    // 3. Handle missing or invalid role
    if (!currentRole) {
      return router.createUrlTree(['/home']);
    }

    // 4. Allow authenticated users if no roles are specified
    if (permittedRoles.length === 0) {
      return true;
    }

    // 5. Check role permissions
    if (permittedRoles.includes(currentRole)) {
      return true;
    }

    // 6. Redirect to the correct dashboard
    const dashboard = getDashboardRoute(currentRole);

    return router.createUrlTree([
      dashboard ?? '/home'
    ]);
  };
};
