import { Routes } from '@angular/router';

/** Reconnaissance (M4) : publique, sans guard ; seul un voyageur connecté a un historique. */
export const RECONNAISSANCE_ROUTES: Routes = [
  {
    path: 'scanner',
    title: 'Scanner un monument',
    loadComponent: () => import('./scanner/scanner').then((m) => m.Scanner),
  },
  {
    path: 'monuments/:id',
    title: 'Monument',
    loadComponent: () => import('./monument-detail/monument-detail').then((m) => m.MonumentDetail),
  },
];
