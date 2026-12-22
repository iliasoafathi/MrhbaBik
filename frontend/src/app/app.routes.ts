import { Routes } from '@angular/router';
import { COMPTE_ROUTES } from './features/compte/compte.routes';
import { DASHBOARD_ROUTES } from './features/dashboard/dashboard.routes';
import { EXPLORATION_ROUTES } from './features/exploration/exploration.routes';
import { PLANNING_ROUTES } from './features/planning/planning.routes';
import { RECONNAISSANCE_ROUTES } from './features/reconnaissance/reconnaissance.routes';

export const routes: Routes = [
  ...DASHBOARD_ROUTES,
  ...COMPTE_ROUTES,
  ...PLANNING_ROUTES,
  ...EXPLORATION_ROUTES,
  ...RECONNAISSANCE_ROUTES,
  { path: '**', redirectTo: '' },
];
