import { inject } from '@angular/core';
import { CanActivateFn, Router, Routes } from '@angular/router';
import { typeContenu } from './contenu.config';

const ressourceConnue: CanActivateFn = (route) =>
  typeContenu(route.paramMap.get('ressource'))
    ? true
    : inject(Router).createUrlTree(['/admin/contenu/lieux']);

/** Administration (EF-31 à EF-33), chargée à la demande derrière adminGuard. */
export const ADMIN_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () => import('./espace/espace').then((m) => m.EspaceAdmin),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'contenu/lieux' },
      { path: 'contenu', pathMatch: 'full', redirectTo: 'contenu/lieux' },
      {
        path: 'contenu/:ressource',
        title: 'Administration du contenu',
        canActivate: [ressourceConnue],
        loadComponent: () => import('./contenu/contenu').then((m) => m.ContenuAdmin),
      },
      {
        path: 'avis',
        title: 'Avis des voyageurs',
        loadComponent: () => import('./avis/avis').then((m) => m.AvisAdmin),
      },
      {
        path: 'statistiques',
        title: 'Statistiques des sentiments',
        loadComponent: () => import('./statistiques/statistiques').then((m) => m.StatistiquesAdmin),
      },
      { path: '**', redirectTo: 'contenu/lieux' },
    ],
  },
];
