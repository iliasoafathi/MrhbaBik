import { Injectable } from '@angular/core';

export type EtatPosition = 'ok' | 'refusee' | 'indisponible';

export interface ResultatPosition {
  etat: EtatPosition;
  latitude?: number;
  longitude?: number;
}

/** Position GPS du navigateur. Ne rejette jamais : le refus ou l'échec sont des états. */
@Injectable({ providedIn: 'root' })
export class PositionService {
  /** @param precise position récente et précise (reconnaissance d'un monument : filtre de 1 km) */
  obtenir({ delaiMs = 8000, precise = false } = {}): Promise<ResultatPosition> {
    if (typeof navigator === 'undefined' || !navigator.geolocation) {
      return Promise.resolve({ etat: 'indisponible' });
    }
    return new Promise((resolve) =>
      navigator.geolocation.getCurrentPosition(
        (p) => resolve({ etat: 'ok', latitude: p.coords.latitude, longitude: p.coords.longitude }),
        (e) => resolve({ etat: e.code === e.PERMISSION_DENIED ? 'refusee' : 'indisponible' }),
        {
          timeout: delaiMs,
          maximumAge: (precise ? 1 : 10) * 60 * 1000,
          enableHighAccuracy: precise,
        },
      ),
    );
  }
}
