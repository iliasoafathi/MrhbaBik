import { Routes } from '@angular/router';
import { COMPTE_ROUTES } from './features/compte/compte.routes';
import { DonneesBientot } from './shared/bientot/bientot';

const bientot = () => import('./shared/bientot/bientot').then((m) => m.Bientot);

export const routes: Routes = [
  // Provisoire : l'accueil deviendra le tableau de bord (public) avec le module M1.
  { path: '', pathMatch: 'full', redirectTo: 'profil' },
  ...COMPTE_ROUTES,
  // Provisoire : écrans « Bientôt disponible » en attendant les modules M2 à M4.
  {
    path: 'planifier',
    title: 'Planifier',
    loadComponent: bientot,
    data: {
      titre: 'Planifier mon voyage',
      icone: 'route',
      description: 'Construisez votre itinéraire jour par jour, avec la météo et les distances.',
    } satisfies DonneesBientot,
  },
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
