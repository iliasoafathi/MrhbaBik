import { Injectable, signal } from '@angular/core';
import { ReconnaissanceDto } from './reconnaissance.models';

/**
 * Photo et résultat en cours, gardés en mémoire seulement : on les retrouve au retour d'une fiche ou de la
 * connexion (favori touché par un visiteur), et ils disparaissent à la fermeture de l'application.
 */
@Injectable({ providedIn: 'root' })
export class ScannerStore {
  readonly photo = signal<Blob | null>(null);
  readonly apercu = signal<string | null>(null);
  readonly resultat = signal<ReconnaissanceDto | null>(null);

  definirPhoto(photo: Blob): void {
    this.effacer();
    this.photo.set(photo);
    this.apercu.set(URL.createObjectURL(photo));
  }

  effacer(): void {
    const url = this.apercu();
    if (url) {
      URL.revokeObjectURL(url);
    }
    this.photo.set(null);
    this.apercu.set(null);
    this.resultat.set(null);
  }
}
