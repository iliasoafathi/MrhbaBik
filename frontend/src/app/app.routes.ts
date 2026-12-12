import { Routes } from '@angular/router';
import { COMPTE_ROUTES } from './features/compte/compte.routes';

export const routes: Routes = [
  // Provisoire : l'accueil deviendra le tableau de bord (public) avec le module M1.
  { path: '', pathMatch: 'full', redirectTo: 'profil' },
  ...COMPTE_ROUTES,
  { path: '**', redirectTo: '' },
];
