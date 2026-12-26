import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink } from '@angular/router';
import { messageErreur } from '../../../core/auth/auth.service';
import { Carte, PointCarte } from '../carte/carte';
import { lienLieu, natureLieu } from '../exploration.models';
import { FavorisStore } from '../favoris.store';
import { OngletsExploration } from '../onglets/onglets';
import { StatutOuvertureBadge } from '../statut/statut';

/** Mes lieux favoris (EF-24) : sur la carte et en liste, avec retrait. Voyageur connecté. */
@Component({
  selector: 'app-favoris',
  imports: [MatButtonModule, MatIconModule, RouterLink, Carte, OngletsExploration, StatutOuvertureBadge],
  templateUrl: './favoris.html',
  styleUrl: './favoris.scss',
})
export class Favoris implements OnInit {
  protected readonly store = inject(FavorisStore);
  protected readonly lienLieu = lienLieu;
  protected readonly natureLieu = natureLieu;

  protected readonly chargement = signal(true);
  protected readonly erreur = signal<string | null>(null);
  protected readonly points = computed<PointCarte[]>(() =>
    this.store.favoris().map((f) => ({
      id: f.lieuId,
      latitude: f.latitude,
      longitude: f.longitude,
      titre: f.nom,
      detail: `${natureLieu(f).libelle} · ${f.ville}`,
      favori: true,
    })),
  );

  ngOnInit(): void {
    this.charger();
  }

  protected charger(): void {
    this.chargement.set(true);
    this.erreur.set(null);
    this.store.charger().subscribe({
      next: () => this.chargement.set(false),
      error: (e: unknown) => {
        this.erreur.set(messageErreur(e, 'Impossible de charger vos favoris.'));
        this.chargement.set(false);
      },
    });
  }

  protected retirer(lieuId: number): void {
    this.store.basculer(lieuId)?.subscribe({
      error: (e: unknown) => this.erreur.set(messageErreur(e, 'Impossible de retirer ce favori.')),
    });
  }
}
