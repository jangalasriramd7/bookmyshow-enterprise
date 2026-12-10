import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

export const customerGuard: CanActivateFn = async () => {
  const auth = inject(AuthService); const router = inject(Router);
  if (!auth.ready()) await new Promise<void>(resolve => {
    const timer = setInterval(() => { if (auth.ready()) { clearInterval(timer); resolve(); } }, 25);
  });
  if (!auth.authenticated()) { await auth.login(); return false; }
  return true;
};
export const adminGuard: CanActivateFn = () => {
  const auth = inject(AuthService); const router = inject(Router);
  return auth.authenticated() && auth.hasRole('ADMIN') ? true : router.createUrlTree(['/']);
};
