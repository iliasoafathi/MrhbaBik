import { Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { messageErreur } from '../../../core/auth/auth.service';
import { BlocAvis } from '../../avis/bloc-avis/bloc-avis';
import { LieuDetailDto, natureLieu } from '../exploration.models';
import { ExplorationService } from '../exploration.service';
import { FavorisStore } from '../favoris.store';
import { StatutOuvertureBadge } from '../statut/statut';

/** Détail d'un lieu (Explorer) : adresse, ouverture, favori et avis des voyageurs. */
@Component({
  selector: 'app-lieu-detail',
  imports: [RouterLink, MatButtonModule, MatIconModule, BlocAvis, StatutOuvertureBadge],
  templateUrl: './lieu-detail.html',
  styleUrl: './lieu-detail.scss',
})
export class LieuDetail implements OnInit {
  private readonly api = inject(ExplorationService);
  private readonly id = Number(inject(ActivatedRoute).snapshot.paramMap.get('id'));
  protected readonly favoris = inject(FavorisStore);
  protected readonly natureLieu = natureLieu;

  protected readonly lieu = signal<LieuDetailDto | null>(null);
  protected readonly erreur = signal<string | null>(null);
  protected readonly erreurFavori = signal<string | null>(null);

  ngOnInit(): void {
    this.favoris.chargerSiBesoin();
    this.charger();
  }

  protected charger(): void {
    this.erreur.set(null);
    this.api.lieu(this.id).subscribe({
      next: (l) => this.lieu.set(l),
      error: (e: unknown) => this.erreur.set(messageErreur(e, 'Impossible de charger ce lieu.')),
    });
  }

  protected basculerFavori(lieuId: number): void {
    this.erreurFavori.set(null);
    this.favoris.basculer(lieuId)?.subscribe({
      error: (e: unknown) =>
        this.erreurFavori.set(messageErreur(e, 'Impossible de mettre à jour vos favoris.')),
    });
  }
}
