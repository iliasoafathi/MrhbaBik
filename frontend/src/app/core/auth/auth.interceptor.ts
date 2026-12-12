import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { AuthService } from './auth.service';

/**
 * Ajoute « Authorization: Bearer <jeton> » aux appels /api.
 * Sur un 401 alors qu'un jeton a été envoyé (jeton refusé par le serveur), ferme la session et renvoie
 * vers la connexion. Un 401 sans jeton (visiteur) est laissé à l'écran appelant.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  if (!req.url.startsWith('/api')) {
    return next(req);
  }
  const auth = inject(AuthService);
  const router = inject(Router);
  const jeton = auth.token;
  const requete = jeton ? req.clone({ setHeaders: { Authorization: `Bearer ${jeton}` } }) : req;

  return next(requete).pipe(
    catchError((erreur: unknown) => {
      if (erreur instanceof HttpErrorResponse && erreur.status === 401 && jeton) {
        auth.deconnexion();
        router.navigate(['/connexion'], { queryParams: { retour: router.url } });
      }
      return throwError(() => erreur);
    }),
  );
};
