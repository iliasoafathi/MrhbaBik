import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, finalize, map, tap } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { FavoriDto } from './exploration.models';
import { ExplorationService } from './exploration.service';

/**
 * Favoris du voyageur connecté (EF-24), partagés entre la liste des lieux, la carte et l'onglet Favoris.
 * Un visiteur qui touche le cœur est envoyé vers la connexion ; l'administrateur n'a pas de favoris.
 */
@Injectable({ providedIn: 'root' })
export class FavorisStore {
  private readonly api = inject(ExplorationService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  private readonly liste = signal<FavoriDto[]>([]);
  private readonly enCours = signal<ReadonlySet<number>>(new Set());
  private chargePour: string | null = null;

  readonly favoris = this.liste.asReadonly();
  readonly ids = computed(() => new Set(this.liste().map((f) => f.lieuId)));
  readonly disponible = computed(() => !this.auth.estAdmin());
  readonly voyageur = computed(() => this.auth.estConnecte() && !this.auth.estAdmin());

  /** Recharge la liste depuis le serveur. */
  charger(): Observable<FavoriDto[]> {
    return this.api.mesFavoris().pipe(
      tap((f) => {
        this.liste.set(f);
        this.chargePour = this.auth.utilisateur()?.email ?? null;
      }),
    );
  }

  /** Charge les favoris une seule fois par session de voyageur (sans effet pour un visiteur). */
  chargerSiBesoin(): void {
    const email = this.auth.utilisateur()?.email ?? null;
    if (!this.voyageur()) {
      this.liste.set([]);
      this.chargePour = null;
    } else if (email !== this.chargePour) {
      this.charger().subscribe({ error: () => this.liste.set([]) });
    }
  }

  estFavori(lieuId: number): boolean {
    return this.ids().has(lieuId);
  }

  estEnCours(lieuId: number): boolean {
    return this.enCours().has(lieuId);
  }

  /** Ajoute ou retire un lieu ; un visiteur est redirigé vers la connexion (retour à la page courante). */
  basculer(lieuId: number): Observable<boolean> | null {
    if (!this.voyageur()) {
      this.router.navigate(['/connexion'], { queryParams: { retour: this.router.url } });
      return null;
    }
    this.marquer(lieuId, true);
    const requete = this.estFavori(lieuId)
      ? this.api.retirerFavori(lieuId).pipe(
          tap(() => this.liste.update((l) => l.filter((f) => f.lieuId !== lieuId))),
          map(() => false),
        )
      : this.api.ajouterFavori(lieuId).pipe(
          tap((f) => this.liste.update((l) => [f, ...l.filter((x) => x.lieuId !== lieuId)])),
          map(() => true),
        );
    return requete.pipe(finalize(() => this.marquer(lieuId, false)));
  }

  private marquer(lieuId: number, actif: boolean): void {
    this.enCours.update((s) => {
      const copie = new Set(s);
      if (actif) {
        copie.add(lieuId);
      } else {
        copie.delete(lieuId);
      }
      return copie;
    });
  }
}
