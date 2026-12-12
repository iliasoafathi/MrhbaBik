import { Routes } from '@angular/router';

/** Tableau de bord (M1) : public, aucun guard. */
export const DASHBOARD_ROUTES: Routes = [
  {
    path: '',
    pathMatch: 'full',
    title: 'Mrhba Bik',
    loadComponent: () => import('./accueil/accueil').then((m) => m.Accueil),
  },
  {
    path: 'evenements/:id',
    title: 'Événement culturel',
    loadComponent: () => import('./evenement-detail/evenement-detail').then((m) => m.EvenementDetail),
  },
];
