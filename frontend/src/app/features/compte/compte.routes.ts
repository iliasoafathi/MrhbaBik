import { Routes } from '@angular/router';
import { connecteGuard, visiteurGuard } from '../../core/auth/auth.guards';

export const COMPTE_ROUTES: Routes = [
  {
    path: 'connexion',
    canActivate: [visiteurGuard],
    title: 'Connexion',
    loadComponent: () => import('./connexion/connexion').then((m) => m.Connexion),
  },
  {
    path: 'inscription',
    canActivate: [visiteurGuard],
    title: 'Inscription',
    loadComponent: () => import('./inscription/inscription').then((m) => m.Inscription),
  },
  {
    path: 'profil',
    canActivate: [connecteGuard],
    title: 'Mon profil',
    loadComponent: () => import('./profil/profil').then((m) => m.Profil),
  },
];
