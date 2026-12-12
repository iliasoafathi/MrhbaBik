import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { ModificationProfilRequest, ProfilDto } from '../../core/auth/auth.models';
import { AuthService } from '../../core/auth/auth.service';

@Injectable({ providedIn: 'root' })
export class ProfilService {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);

  consulter(): Observable<ProfilDto> {
    return this.http.get<ProfilDto>('/api/profil').pipe(tap((p) => this.auth.mettreAJourProfil(p)));
  }

  modifier(requete: ModificationProfilRequest): Observable<ProfilDto> {
    return this.http.put<ProfilDto>('/api/profil', requete).pipe(tap((p) => this.auth.mettreAJourProfil(p)));
  }
}
