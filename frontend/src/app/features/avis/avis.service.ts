import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Page } from '../planning/planning.models';
import { AvisDto, AvisPublieDto, AvisRequest, ResumeAvisDto, Sentiment } from './avis.models';

/** Appels des avis (M5). Lecture publique ; écriture : voyageur connecté, sur son propre avis. */
@Injectable({ providedIn: 'root' })
export class AvisService {
  private readonly http = inject(HttpClient);

  /** EF-28 : du plus récent au plus ancien. */
  avis(lieuId: number, sentiment: Sentiment | null, page = 0): Observable<Page<AvisDto>> {
    let params = new HttpParams().set('page', page);
    if (sentiment) {
      params = params.set('sentiment', sentiment);
    }
    return this.http.get<Page<AvisDto>>(`/api/lieux/${lieuId}/avis`, { params });
  }

  resume(lieuId: number): Observable<ResumeAvisDto> {
    return this.http.get<ResumeAvisDto>(`/api/lieux/${lieuId}/avis/resume`);
  }

  /** null si le voyageur n'a pas encore donné son avis (réponse 204). */
  monAvis(lieuId: number): Observable<AvisDto | null> {
    return this.http.get<AvisDto | null>(`/api/lieux/${lieuId}/avis/mien`);
  }

  /** EF-29 */
  publier(lieuId: number, requete: AvisRequest): Observable<AvisPublieDto> {
    return this.http.post<AvisPublieDto>(`/api/lieux/${lieuId}/avis`, requete);
  }

  modifier(avisId: number, requete: AvisRequest): Observable<AvisPublieDto> {
    return this.http.put<AvisPublieDto>(`/api/avis/${avisId}`, requete);
  }

  /** EF-30 */
  supprimer(avisId: number): Observable<void> {
    return this.http.delete<void>(`/api/avis/${avisId}`);
  }
}
