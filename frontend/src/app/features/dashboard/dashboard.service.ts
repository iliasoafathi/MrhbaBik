import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  EvenementDto,
  EvenementResumeDto,
  NumeroUrgenceDto,
  PageDto,
  ServiceVoyageurDto,
  TableauDeBordDto,
  TypeService,
} from './dashboard.models';

/** Appels du tableau de bord (M1). Tous publics : aucun jeton requis. */
@Injectable({ providedIn: 'root' })
export class DashboardService {
  private readonly http = inject(HttpClient);

  /** Sans position : contexte de la ville par défaut. */
  tableauDeBord(position?: { latitude: number; longitude: number }): Observable<TableauDeBordDto> {
    let params = new HttpParams();
    if (position) {
      params = params.set('lat', position.latitude).set('lon', position.longitude);
    }
    return this.http.get<TableauDeBordDto>('/api/tableau-de-bord', { params });
  }

  servicesVoyageurs(type?: TypeService): Observable<ServiceVoyageurDto[]> {
    const params = type ? new HttpParams().set('type', type) : undefined;
    return this.http.get<ServiceVoyageurDto[]>('/api/services-voyageurs', { params });
  }

  /** Sans ville : numéros nationaux uniquement. */
  numerosUrgence(villeId?: number): Observable<NumeroUrgenceDto[]> {
    const params = villeId ? new HttpParams().set('villeId', villeId) : undefined;
    return this.http.get<NumeroUrgenceDto[]>('/api/numeros-urgence', { params });
  }

  evenements(page = 0, taille = 6): Observable<PageDto<EvenementResumeDto>> {
    const params = new HttpParams().set('page', page).set('taille', taille);
    return this.http.get<PageDto<EvenementResumeDto>>('/api/evenements', { params });
  }

  evenement(id: number): Observable<EvenementDto> {
    return this.http.get<EvenementDto>(`/api/evenements/${id}`);
  }
}
