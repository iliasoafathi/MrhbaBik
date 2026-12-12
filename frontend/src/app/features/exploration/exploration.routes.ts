import { Routes } from '@angular/router';
import { voyageurGuard } from '../../core/auth/auth.guards';

/**
 * Exploration (M3). Lieux, catalogue et détail d'une activité : publics, sans guard.
 * Favoris (EF-24) : voyageur connecté uniquement.
 */
export const EXPLORATION_ROUTES: Routes = [
  {
    path: 'explorer',
    title: 'Explorer autour de moi',
    loadComponent: () => import('./lieux/lieux').then((m) => m.Lieux),
  },
  {
    path: 'explorer/activites',
    title: 'Activités',
    loadComponent: () => import('./activites/activites').then((m) => m.Activites),
  },
  {
    path: 'explorer/activites/:id',
    title: 'Activité',
    loadComponent: () => import('./activite-detail/activite-detail').then((m) => m.ActiviteDetail),
  },
  {
    path: 'explorer/favoris',
    title: 'Mes favoris',
    canActivate: [voyageurGuard],
    loadComponent: () => import('./favoris/favoris').then((m) => m.Favoris),
  },
];
