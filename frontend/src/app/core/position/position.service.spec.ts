import { TestBed } from '@angular/core/testing';
import { PositionService } from './position.service';

describe('PositionService', () => {
  const original = Object.getOwnPropertyDescriptor(navigator, 'geolocation');

  function simulerGeolocalisation(getCurrentPosition: Geolocation['getCurrentPosition'] | undefined): void {
    Object.defineProperty(navigator, 'geolocation', {
      configurable: true,
      value: getCurrentPosition ? { getCurrentPosition } : undefined,
    });
  }

  afterEach(() => {
    if (original) {
      Object.defineProperty(navigator, 'geolocation', original);
    } else {
      delete (navigator as { geolocation?: Geolocation }).geolocation;
    }
  });

  it('renvoie la position quand elle est autorisée', async () => {
    simulerGeolocalisation((succes) =>
      succes({ coords: { latitude: 31.63, longitude: -7.98 } } as GeolocationPosition),
    );
    const resultat = await TestBed.inject(PositionService).obtenir();
    expect(resultat).toEqual({ etat: 'ok', latitude: 31.63, longitude: -7.98 });
  });

  it('signale un refus sans rejeter', async () => {
    simulerGeolocalisation((_succes, echec) =>
      echec?.({ code: 1, PERMISSION_DENIED: 1 } as GeolocationPositionError),
    );
    expect((await TestBed.inject(PositionService).obtenir()).etat).toBe('refusee');
  });

  it('signale une position introuvable (délai dépassé)', async () => {
    simulerGeolocalisation((_succes, echec) =>
      echec?.({ code: 3, PERMISSION_DENIED: 1 } as GeolocationPositionError),
    );
    expect((await TestBed.inject(PositionService).obtenir()).etat).toBe('indisponible');
  });

  it('gère un navigateur sans géolocalisation', async () => {
    simulerGeolocalisation(undefined);
    expect((await TestBed.inject(PositionService).obtenir()).etat).toBe('indisponible');
  });
});
