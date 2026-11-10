import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Role } from './api.models';
import { AuthService } from './auth.service';

function requireRole(role: Role): CanActivateFn {
  return (_route, state) => {
    const auth = inject(AuthService);
    if (auth.token() && auth.role() === role) return true;
    return inject(Router).createUrlTree(['/login'], { queryParams: { returnUrl: state.url } });
  };
}

export const customerGuard = requireRole('CUSTOMER');
export const adminGuard = requireRole('ADMIN');
