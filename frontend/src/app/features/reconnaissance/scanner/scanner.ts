import { Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { Subscription } from 'rxjs';
import { messageErreur } from '../../../core/auth/auth.service';
import { EtatPosition, PositionService } from '../../../core/position/position.service';
import { VilleDto } from '../../dashboard/dashboard.models';
import { CentreRecherche } from '../../exploration/exploration.models';
import { ChoixManuel } from '../choix-manuel/choix-manuel';
import { FicheMonument } from '../fiche/fiche';
import { compresserImage } from '../photo';
import { StatutReconnaissance } from '../reconnaissance.models';
import { ReconnaissanceService } from '../reconnaissance.service';
import { ScannerStore } from '../scanner.store';

const ECHECS: Record<Exclude<StatutReconnaissance, 'RECONNU'>, { titre: string; texte: string }> = {
  NON_RECONNU: {
    titre: 'Monument non reconnu',
    texte:
      'Essayez une photo plus nette, avec le monument en entier, ou choisissez-le vous-même dans la liste.',
  },
  AUCUN_MONUMENT_PROCHE: {
    titre: 'Aucun monument connu à proximité',
    texte: 'Choisissez une ville pour chercher le monument vous-même.',
  },
  SERVICE_INDISPONIBLE: {
    titre: 'Reconnaissance indisponible',
    texte:
      'Le service de reconnaissance ne répond pas pour le moment. Réessayez plus tard, ou choisissez le monument vous-même.',
  },
};

/**
 * Scanner un monument (EF-25 à EF-27) : photo, aperçu, lieu de la prise de vue, puis fiche ou choix manuel.
 * Ouvert au visiteur ; seul un voyageur connecté a un historique, sans la photo.
 */
@Component({
  selector: 'app-scanner',
  imports: [
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatProgressBarModule,
    MatSelectModule,
    ChoixManuel,
    FicheMonument,
  ],
  templateUrl: './scanner.html',
  styleUrl: './scanner.scss',
})
export class Scanner implements OnInit, OnDestroy {
  private readonly api = inject(ReconnaissanceService);
  private readonly gps = inject(PositionService);
  protected readonly store = inject(ScannerStore);

  protected readonly villes = signal<VilleDto[]>([]);
  protected readonly villeId = signal<number | null>(null);
  protected readonly source = signal<'gps' | 'ville'>('gps');
  protected readonly etatPosition = signal<EtatPosition | 'recherche'>('recherche');
  private readonly position = signal<{ latitude: number; longitude: number } | null>(null);

  protected readonly preparation = signal(false);
  protected readonly envoi = signal(false);
  protected readonly erreur = signal<string | null>(null);
  private requete?: Subscription;
  private demandePosition = 0;

  protected readonly lieu = computed<CentreRecherche | null>(() => {
    const villeId = this.villeId();
    if (this.source() === 'gps') {
      return this.position();
    }
    return villeId === null ? null : { villeId };
  });
  protected readonly echec = computed(() => {
    const statut = this.store.resultat()?.statut;
    return statut && statut !== 'RECONNU' ? ECHECS[statut] : null;
  });
  protected readonly confiance = computed(() =>
    Math.round((this.store.resultat()?.scoreConfiance ?? 0) * 100),
  );

  ngOnInit(): void {
    this.api.villes().subscribe({
      next: (v) => this.villes.set(v),
      error: () => this.villes.set([]),
    });
    if (this.store.photo() && !this.store.resultat()) {
      this.localiser();
    }
  }

  ngOnDestroy(): void {
    this.requete?.unsubscribe();
  }

  /** EF-25 : photo prise ou importée, préparée dans le navigateur avant l'aperçu. */
  protected async choisirPhoto(evenement: Event): Promise<void> {
    const champ = evenement.target as HTMLInputElement;
    const fichier = champ.files?.[0];
    champ.value = ''; // permet de rechoisir le même fichier
    if (!fichier) {
      return;
    }
    this.erreur.set(null);
    this.preparation.set(true);
    try {
      this.store.definirPhoto(await compresserImage(fichier));
      this.localiser();
    } catch {
      this.erreur.set(
        "Ce fichier n'est pas une photo lisible par votre navigateur. Essayez une photo JPEG ou PNG.",
      );
    } finally {
      this.preparation.set(false);
    }
  }

  /** Position demandée seulement une fois la photo choisie ; sans GPS, l'écran propose une ville. */
  protected async localiser(): Promise<void> {
    const demande = ++this.demandePosition;
    this.source.set('gps');
    this.position.set(null);
    this.etatPosition.set('recherche');
    const r = await this.gps.obtenir({ precise: true });
    if (demande !== this.demandePosition) {
      return; // une ville a été choisie ou le GPS relancé entre-temps
    }
    this.etatPosition.set(r.etat);
    if (r.etat === 'ok' && r.latitude !== undefined && r.longitude !== undefined) {
      this.position.set({ latitude: r.latitude, longitude: r.longitude });
    } else {
      this.source.set('ville');
    }
  }

  protected passerEnModeVille(): void {
    this.demandePosition++;
    this.source.set('ville');
  }

  protected identifier(): void {
    const photo = this.store.photo();
    const lieu = this.lieu();
    if (!photo || !lieu || this.envoi()) {
      return;
    }
    this.envoi.set(true);
    this.erreur.set(null);
    this.requete = this.api.reconnaitre(photo, lieu).subscribe({
      next: (r) => {
        this.store.resultat.set(r);
        this.envoi.set(false);
      },
      error: (e: unknown) => {
        this.erreur.set(messageErreur(e, "Impossible d'envoyer la photo. Réessayez."));
        this.envoi.set(false);
      },
    });
  }

  /** Même photo, par exemple après une panne ou en changeant de ville. */
  protected reessayer(): void {
    this.store.resultat.set(null);
    if (!this.lieu()) {
      this.localiser();
    }
  }

  protected recommencer(): void {
    this.demandePosition++;
    this.erreur.set(null);
    this.store.effacer();
  }
}
