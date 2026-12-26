import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { VilleDto } from '../dashboard/dashboard.models';
import { Page } from '../planning/planning.models';
import {
  ActiviteDto,
  ActiviteResumeDto,
  CentreRecherche,
  FavoriDto,
  FiltreLieu,
  FiltresActivites,
  LieuDetailDto,
  LieuProximiteDto,
} from './exploration.models';

/**
 * Appels de l'exploration (M3). Lieux et activités : publics.
 * Favoris : voyageur connecté (jeton ajouté par l'intercepteur).
 */
@Injectable({ providedIn: 'root' })
export class ExplorationService {
  private readonly http = inject(HttpClient);

  villes(): Observable<VilleDto[]> {
    return this.http.get<VilleDto[]>('/api/villes');
  }

  /** EF-20, EF-21 : lieux dans un rayon (mètres), du plus proche au plus éloigné. */
  lieuxAProximite(
    centre: CentreRecherche,
    rayon: number,
    categorie: FiltreLieu | null,
    page = 0,
    taille = 50,
  ): Observable<Page<LieuProximiteDto>> {
    let params = new HttpParams().set('rayon', rayon).set('page', page).set('taille', taille);
    params =
      'villeId' in centre
        ? params.set('villeId', centre.villeId)
        : params.set('latitude', centre.latitude).set('longitude', centre.longitude);
    if (categorie) {
      params = params.set('categorie', categorie);
    }
    return this.http.get<Page<LieuProximiteDto>>('/api/lieux/proximite', { params });
  }

  lieu(id: number): Observable<LieuDetailDto> {
    return this.http.get<LieuDetailDto>(`/api/lieux/${id}`);
  }

  /** EF-22 : catalogue filtré. */
  activites(filtres: FiltresActivites, page = 0): Observable<Page<ActiviteResumeDto>> {
    let params = new HttpParams().set('page', page);
    if (filtres.villeId != null) {
      params = params.set('villeId', filtres.villeId);
    }
    if (filtres.type) {
      params = params.set('type', filtres.type);
    }
    if (filtres.prixMax != null) {
      params = params.set('prixMax', filtres.prixMax);
    }
    const recherche = filtres.recherche?.trim();
    if (recherche) {
      params = params.set('recherche', recherche);
    }
    return this.http.get<Page<ActiviteResumeDto>>('/api/activites', { params });
  }

  activite(id: number): Observable<ActiviteDto> {
    return this.http.get<ActiviteDto>(`/api/activites/${id}`);
  }

  /** EF-24 */
  mesFavoris(): Observable<FavoriDto[]> {
    return this.http.get<FavoriDto[]>('/api/favoris');
  }

  ajouterFavori(lieuId: number): Observable<FavoriDto> {
    return this.http.put<FavoriDto>(`/api/favoris/${lieuId}`, null);
  }

  retirerFavori(lieuId: number): Observable<void> {
    return this.http.delete<void>(`/api/favoris/${lieuId}`);
  }
}
