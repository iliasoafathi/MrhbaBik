import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { VilleDto } from '../dashboard/dashboard.models';
import { CentreRecherche } from '../exploration/exploration.models';
import { FicheMonumentDto, MonumentProcheDto, ReconnaissanceDto } from './reconnaissance.models';

/** Appels de la reconnaissance (M4), publics ; le jeton d'un voyageur est ajouté par l'intercepteur. */
@Injectable({ providedIn: 'root' })
export class ReconnaissanceService {
  private readonly http = inject(HttpClient);

  villes(): Observable<VilleDto[]> {
    return this.http.get<VilleDto[]>('/api/villes');
  }

  /** EF-26 : photo déjà compressée, et lieu de la prise de vue (position GPS ou ville). */
  reconnaitre(photo: Blob, lieu: CentreRecherche): Observable<ReconnaissanceDto> {
    const corps = new FormData();
    corps.append('image', photo, 'photo.jpg');
    for (const [cle, valeur] of Object.entries(lieu)) {
      corps.append(cle, String(valeur));
    }
    return this.http.post<ReconnaissanceDto>('/api/reconnaissances', corps);
  }

  /** EF-27 : monuments d'une ville, pour le choix manuel. */
  monumentsDeLaVille(villeId: number): Observable<MonumentProcheDto[]> {
    return this.http.get<MonumentProcheDto[]>('/api/monuments', {
      params: new HttpParams().set('villeId', villeId),
    });
  }

  ficheMonument(id: number): Observable<FicheMonumentDto> {
    return this.http.get<FicheMonumentDto>(`/api/monuments/${id}`);
  }
}
