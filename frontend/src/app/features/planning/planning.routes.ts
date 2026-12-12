import { Routes } from '@angular/router';
import { voyageurGuard } from '../../core/auth/auth.guards';

/**
 * Planning (M2). Génération et lien partagé : publics, sans guard.
 * « Mes voyages » (EF-19) : voyageur connecté uniquement.
 */
export const PLANNING_ROUTES: Routes = [
  {
    path: 'planifier',
    title: 'Planifier mon voyage',
    loadComponent: () => import('./planifier/planifier').then((m) => m.Planifier),
  },
  {
    path: 'planifier/mes-voyages',
    title: 'Mes voyages',
    canActivate: [voyageurGuard],
    loadComponent: () => import('./mes-voyages/mes-voyages').then((m) => m.MesVoyages),
  },
  {
    path: 'planifier/mes-voyages/:id',
    title: 'Mon voyage',
    canActivate: [voyageurGuard],
    loadComponent: () => import('./mon-voyage/mon-voyage').then((m) => m.MonVoyage),
  },
  {
    path: 'voyages/partages/:lien',
    title: 'Voyage partagé',
    loadComponent: () => import('./voyage-partage/voyage-partage').then((m) => m.VoyagePartage),
  },
];
