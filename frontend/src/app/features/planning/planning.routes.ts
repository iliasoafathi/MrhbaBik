import { Routes } from '@angular/router';

/** Planning (M2) : génération publique, aucun guard. */
export const PLANNING_ROUTES: Routes = [
  {
    path: 'planifier',
    title: 'Planifier mon voyage',
    loadComponent: () => import('./planifier/planifier').then((m) => m.Planifier),
  },
];
