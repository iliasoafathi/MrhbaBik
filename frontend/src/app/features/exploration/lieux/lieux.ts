import { Subscription } from 'rxjs';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatSelectModule } from '@angular/material/select';
import { RouterLink } from '@angular/router';
import { messageErreur } from '../../../core/auth/auth.service';
import { PositionService } from '../../../core/position/position.service';
import { VilleDto } from '../../dashboard/dashboard.models';
import { Carte, PointCarte } from '../carte/carte';
import {
  CentreRecherche,
  FILTRES_LIEUX,
  FiltreLieu,
  LieuProximiteDto,
  formaterDistance,
  formaterRayon,
  lienLieu,
  natureLieu,
} from '../exploration.models';
import { ExplorationService } from '../exploration.service';
import { FavorisStore } from '../favoris.store';
import { OngletsExploration } from '../onglets/onglets';
import { StatutOuvertureBadge } from '../statut/statut';

/** Rayons proposés (mètres) ; le dernier est la limite du serveur. */
export const RAYONS = [1000, 2000, 5000, 10000, 25000, 50000];

type EtatPosition = 'recherche' | 'ok' | 'refusee' | 'indisponible';

/**
 * Lieux à proximité (EF-20) filtrés par catégorie (EF-21), en liste ou sur la carte, avec les favoris (EF-24).
 * Sans GPS (refus, échec) ou loin des villes en base : choix d'une ville, dont le centre sert de point de départ.
 */
@Component({
  selector: 'app-lieux',
  imports: [
    FormsModule,
    MatButtonModule,
    MatButtonToggleModule,
    MatFormFieldModule,
    MatIconModule,
    MatSelectModule,
    RouterLink,
    Carte,
    OngletsExploration,
    StatutOuvertureBadge,
  ],
  templateUrl: './lieux.html',
  styleUrl: './lieux.scss',
})
export class Lieux implements OnInit {
  private readonly api = inject(ExplorationService);
  private readonly gps = inject(PositionService);
  protected readonly favoris = inject(FavorisStore);

  protected readonly filtres = FILTRES_LIEUX;
  protected readonly rayons = RAYONS;
  protected readonly formaterDistance = formaterDistance;
  protected readonly formaterRayon = formaterRayon;
  protected readonly lienLieu = lienLieu;
  protected readonly natureLieu = natureLieu;

  protected readonly etatPosition = signal<EtatPosition>('recherche');
  private readonly position = signal<{ latitude: number; longitude: number } | null>(null);
  protected readonly source = signal<'gps' | 'ville'>('gps');
  protected readonly villes = signal<VilleDto[]>([]);
  protected readonly villeId = signal<number | null>(null);
  protected readonly rayon = signal(2000);
  protected readonly filtre = signal<FiltreLieu | null>(null);
  protected readonly mode = signal<'liste' | 'carte'>('liste');

  protected readonly lieux = signal<LieuProximiteDto[]>([]);
  private requete?: Subscription;
  protected readonly chargement = signal(false);
  protected readonly erreur = signal<string | null>(null);
  protected readonly page = signal(0);
  private readonly totalPages = signal(0);
  protected readonly encorePlus = computed(() => this.page() + 1 < this.totalPages());

  protected readonly centre = computed<CentreRecherche | null>(() => {
    const villeId = this.villeId();
    if (this.source() === 'ville') {
      return villeId === null ? null : { villeId };
    }
    return this.position();
  });
  /** Position affichée sur la carte (uniquement le GPS : le centre d'une ville n'est pas « vous »). */
  protected readonly positionCarte = computed(() => (this.source() === 'gps' ? this.position() : null));
  protected readonly rayonSuivant = computed(() => RAYONS.find((r) => r > this.rayon()) ?? null);
  private readonly ville = computed(() => this.villes().find((v) => v.id === this.villeId()) ?? null);
  protected readonly nomVille = computed(() => this.ville()?.nom ?? '');
  /** Centre de la carte en mode ville : centre de la ville choisie (coordonnées renvoyées par /api/villes). */
  protected readonly centreCarte = computed(() => {
    const v = this.source() === 'ville' ? this.ville() : null;
    return v ? { latitude: v.latitude, longitude: v.longitude } : null;
  });
  protected readonly points = computed<PointCarte[]>(() =>
    this.lieux().map((l) => ({
      id: l.id,
      latitude: l.latitude,
      longitude: l.longitude,
      titre: l.nom,
      detail: `${natureLieu(l).libelle} · ${formaterDistance(l.distanceMetres)}`,
      favori: this.favoris.ids().has(l.id),
    })),
  );

  ngOnInit(): void {
    this.favoris.chargerSiBesoin();
    this.api.villes().subscribe({ next: (v) => this.villes.set(v), error: () => this.villes.set([]) });
    this.localiser();
  }

  protected async localiser(): Promise<void> {
    this.etatPosition.set('recherche');
    const r = await this.gps.obtenir();
    if (r.etat === 'ok' && r.latitude !== undefined && r.longitude !== undefined) {
      this.position.set({ latitude: r.latitude, longitude: r.longitude });
      this.etatPosition.set('ok');
      this.source.set('gps');
      this.charger(0);
    } else {
      this.etatPosition.set(r.etat);
      this.source.set('ville');
      this.charger(0);
    }
  }

  protected choisirVille(id: number): void {
    this.villeId.set(id);
    this.source.set('ville');
    this.charger(0);
  }

  /** Affiche le choix de ville (ex. utilisateur loin des villes en base). */
  protected passerEnModeVille(): void {
    this.source.set('ville');
    this.lieux.set([]);
    this.totalPages.set(0);
    if (this.villeId() !== null) {
      this.charger(0);
    }
  }

  protected choisirFiltre(f: FiltreLieu | null): void {
    this.filtre.set(f);
    this.charger(0);
  }

  protected choisirRayon(r: number): void {
    this.rayon.set(r);
    this.charger(0);
  }

  protected charger(page: number): void {
    const centre = this.centre();
    if (!centre) {
      return;
    }
    this.chargement.set(true);
    this.erreur.set(null);
    // Une nouvelle recherche annule la précédente : une réponse tardive n'écrase jamais la plus récente.
    this.requete?.unsubscribe();
    this.requete = this.api.lieuxAProximite(centre, this.rayon(), this.filtre(), page).subscribe({
      next: (p) => {
        this.lieux.update((l) => (page === 0 ? p.content : [...l, ...p.content]));
        this.page.set(p.page.number);
        this.totalPages.set(p.page.totalPages);
        this.chargement.set(false);
      },
      error: (e: unknown) => {
        this.erreur.set(messageErreur(e, 'Impossible de charger les lieux.'));
        this.chargement.set(false);
      },
    });
  }

  protected basculerFavori(lieuId: number): void {
    this.favoris.basculer(lieuId)?.subscribe({
      error: (e: unknown) => this.erreur.set(messageErreur(e, 'Impossible de mettre à jour vos favoris.')),
    });
  }
}
