import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Sentiment } from '../avis/avis.models';
import { VilleDto } from '../dashboard/dashboard.models';
import { Page } from '../planning/planning.models';
import {
  AvisAdminDto,
  ElementContenu,
  FiltresContenu,
  FiltresStatistiques,
  LieuAvecAvisDto,
  PartenaireDto,
  RequeteContenu,
  Ressource,
  StatistiquesAvisDto,
} from './admin.models';

/** Appels de l'administration (EF-31 à EF-33). Les avis sont en lecture seule. */
@Injectable({ providedIn: 'root' })
export class AdminService {
  private readonly http = inject(HttpClient);

  villes(): Observable<VilleDto[]> {
    return this.http.get<VilleDto[]>('/api/villes');
  }

  partenaires(): Observable<PartenaireDto[]> {
    return this.http.get<PartenaireDto[]>('/api/admin/partenaires');
  }

  /** EF-31 */
  lister(ressource: Ressource, filtres: FiltresContenu = {}): Observable<Page<ElementContenu>> {
    let params = new HttpParams().set('page', filtres.page ?? 0);
    const recherche = filtres.recherche?.trim();
    if (recherche) {
      params = params.set('recherche', recherche);
    }
    if (filtres.villeId != null) {
      params = params.set('villeId', filtres.villeId);
    }
    return this.http.get<Page<ElementContenu>>(`/api/admin/${ressource}`, { params });
  }

  creer(ressource: Ressource, requete: RequeteContenu): Observable<ElementContenu> {
    return this.http.post<ElementContenu>(`/api/admin/${ressource}`, requete);
  }

  modifier(ressource: Ressource, id: number, requete: RequeteContenu): Observable<ElementContenu> {
    return this.http.put<ElementContenu>(`/api/admin/${ressource}/${id}`, requete);
  }

  supprimer(ressource: Ressource, id: number): Observable<void> {
    return this.http.delete<void>(`/api/admin/${ressource}/${id}`);
  }

  /** EF-32 */
  avis(sentiment: Sentiment | null, page = 0): Observable<Page<AvisAdminDto>> {
    let params = new HttpParams().set('page', page);
    if (sentiment) {
      params = params.set('sentiment', sentiment);
    }
    return this.http.get<Page<AvisAdminDto>>('/api/admin/avis', { params });
  }

  /** EF-33 */
  statistiques(filtres: FiltresStatistiques = {}): Observable<StatistiquesAvisDto> {
    let params = new HttpParams();
    if (filtres.lieuId != null) {
      params = params.set('lieuId', filtres.lieuId);
    }
    if (filtres.debut) {
      params = params.set('debut', filtres.debut);
    }
    if (filtres.fin) {
      params = params.set('fin', filtres.fin);
    }
    return this.http.get<StatistiquesAvisDto>('/api/admin/avis/statistiques', { params });
  }

  lieuxAvecAvis(): Observable<LieuAvecAvisDto[]> {
    return this.http.get<LieuAvecAvisDto[]>('/api/admin/avis/lieux');
  }
}
