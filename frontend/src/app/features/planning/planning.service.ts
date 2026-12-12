import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { VilleDto } from '../dashboard/dashboard.models';
import {
  CriteresVoyageRequest,
  Page,
  PartageDto,
  VoyageGenereDto,
  VoyageResumeDto,
  VoyageSauvegardeDto,
} from './planning.models';

/**
 * Appels du planning (M2). Génération et lien partagé : publics.
 * Sauvegarde et « Mes voyages » : voyageur connecté (jeton ajouté par l'intercepteur).
 */
@Injectable({ providedIn: 'root' })
export class PlanningService {
  private readonly http = inject(HttpClient);

  villes(): Observable<VilleDto[]> {
    return this.http.get<VilleDto[]>('/api/villes');
  }

  generer(criteres: CriteresVoyageRequest): Observable<VoyageGenereDto> {
    return this.http.post<VoyageGenereDto>('/api/voyages/generer', criteres);
  }

  /** EF-18 : le serveur régénère le voyage à partir des critères et renvoie la version sauvegardée. */
  sauvegarder(criteres: CriteresVoyageRequest): Observable<VoyageSauvegardeDto> {
    return this.http.post<VoyageSauvegardeDto>('/api/voyages', criteres);
  }

  mesVoyages(page = 0): Observable<Page<VoyageResumeDto>> {
    return this.http.get<Page<VoyageResumeDto>>('/api/voyages', {
      params: new HttpParams().set('page', page),
    });
  }

  consulter(id: number): Observable<VoyageSauvegardeDto> {
    return this.http.get<VoyageSauvegardeDto>(`/api/voyages/${id}`);
  }

  partager(id: number): Observable<PartageDto> {
    return this.http.post<PartageDto>(`/api/voyages/${id}/partage`, null);
  }

  supprimer(id: number): Observable<void> {
    return this.http.delete<void>(`/api/voyages/${id}`);
  }

  consulterPartage(lienPartage: string): Observable<VoyageGenereDto> {
    return this.http.get<VoyageGenereDto>(
      `/api/voyages/partages/${encodeURIComponent(lienPartage)}`,
    );
  }
}

/** Adresse publique d'un voyage partagé, à copier ou envoyer. */
export function urlPartage(lienPartage: string, origine = window.location.origin): string {
  return `${origine}/voyages/partages/${lienPartage}`;
}
