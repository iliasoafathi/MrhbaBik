import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { VilleDto } from '../dashboard/dashboard.models';
import { CriteresVoyageRequest, VoyageGenereDto } from './planning.models';

/** Appels du planning (M2). Génération publique : aucun jeton requis, rien n'est sauvegardé. */
@Injectable({ providedIn: 'root' })
export class PlanningService {
  private readonly http = inject(HttpClient);

  villes(): Observable<VilleDto[]> {
    return this.http.get<VilleDto[]>('/api/villes');
  }

  generer(criteres: CriteresVoyageRequest): Observable<VoyageGenereDto> {
    return this.http.post<VoyageGenereDto>('/api/voyages/generer', criteres);
  }
}
