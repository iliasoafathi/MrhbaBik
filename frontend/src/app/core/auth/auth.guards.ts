import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/** Réservé aux utilisateurs connectés (voyageur ou administrateur). */
export const connecteGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  return auth.token !== null
    ? true
    : inject(Router).createUrlTree(['/connexion'], { queryParams: { retour: state.url } });
};

/** Réservé à l'administrateur ; un voyageur connecté est renvoyé à l'accueil. */
export const adminGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.token === null) {
    return router.createUrlTree(['/connexion'], { queryParams: { retour: state.url } });
  }
  return auth.estAdmin() ? true : router.createUrlTree(['/']);
};

/** Réservé au voyageur connecté (ses voyages, ses favoris) ; un administrateur est renvoyé à l'accueil. */
export const voyageurGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.token === null) {
    return router.createUrlTree(['/connexion'], { queryParams: { retour: state.url } });
  }
  return auth.estAdmin() ? router.createUrlTree(['/']) : true;
};

/** Pages connexion / inscription : inutiles si déjà connecté. */
export const visiteurGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.token === null ? true : inject(Router).createUrlTree(['/']);
};
