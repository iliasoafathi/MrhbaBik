import { Routes } from '@angular/router';
import { COMPTE_ROUTES } from './features/compte/compte.routes';
import { DASHBOARD_ROUTES } from './features/dashboard/dashboard.routes';
import { PLANNING_ROUTES } from './features/planning/planning.routes';
import { DonneesBientot } from './shared/bientot/bientot';

const bientot = () => import('./shared/bientot/bientot').then((m) => m.Bientot);

export const routes: Routes = [
  ...DASHBOARD_ROUTES,
  ...COMPTE_ROUTES,
  ...PLANNING_ROUTES,
  // Provisoire : écrans « Bientôt disponible » en attendant les modules M3 et M4.
  {
    path: 'explorer',
    title: 'Explorer',
    loadComponent: bientot,
    data: {
      titre: 'Explorer autour de moi',
      icone: 'explore',
      description: 'Découvrez les lieux, restaurants et monuments à proximité sur la carte.',
    } satisfies DonneesBientot,
  },
  {
    path: 'scanner',
    title: 'Scanner un monument',
    loadComponent: bientot,
    data: {
      titre: 'Scanner un monument',
      icone: 'photo_camera',
      description: 'Prenez un monument en photo pour découvrir son histoire.',
    } satisfies DonneesBientot,
  },
  { path: '**', redirectTo: '' },
];
