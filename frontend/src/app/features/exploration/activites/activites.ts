import { DecimalPipe } from '@angular/common';
import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { RouterLink } from '@angular/router';
import { Subject, Subscription, debounceTime } from 'rxjs';
import { messageErreur } from '../../../core/auth/auth.service';
import { VilleDto } from '../../dashboard/dashboard.models';
import {
  ActiviteResumeDto,
  TYPES_ACTIVITE,
  TypeActivite,
  iconeTypeActivite,
  libelleTypeActivite,
} from '../exploration.models';
import { ExplorationService } from '../exploration.service';
import { OngletsExploration } from '../onglets/onglets';

/** Catalogue d'activités (EF-22) : ville, type, prix maximum et recherche libre. Consultation publique. */
@Component({
  selector: 'app-activites',
  imports: [
    DecimalPipe,
    FormsModule,
    RouterLink,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatSelectModule,
    OngletsExploration,
  ],
  templateUrl: './activites.html',
  styleUrl: './activites.scss',
})
export class Activites implements OnInit {
  private readonly api = inject(ExplorationService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly saisie = new Subject<void>();

  protected readonly types = TYPES_ACTIVITE;
  protected readonly libelleType = libelleTypeActivite;
  protected readonly iconeType = iconeTypeActivite;

  protected readonly villes = signal<VilleDto[]>([]);
  protected readonly villeId = signal<number | null>(null);
  protected readonly type = signal<TypeActivite | null>(null);
  protected readonly prixMax = signal<number | null>(null);
  protected readonly recherche = signal('');

  protected readonly activites = signal<ActiviteResumeDto[]>([]);
  private requete?: Subscription;
  protected readonly chargement = signal(true);
  protected readonly erreur = signal<string | null>(null);
  protected readonly page = signal(0);
  private readonly totalPages = signal(0);
  protected readonly encorePlus = computed(() => this.page() + 1 < this.totalPages());
  protected readonly filtresActifs = computed(
    () => this.villeId() !== null || this.type() !== null || this.prixMax() !== null || this.recherche().trim() !== '',
  );

  ngOnInit(): void {
    this.api.villes().subscribe({ next: (v) => this.villes.set(v), error: () => this.villes.set([]) });
    // Champs saisis au clavier : une requête après une courte pause
    this.saisie.pipe(debounceTime(300), takeUntilDestroyed(this.destroyRef)).subscribe(() => this.charger(0));
    this.charger(0);
  }

  protected changerVille(id: number | null): void {
    this.villeId.set(id);
    this.charger(0);
  }

  protected changerType(t: TypeActivite | null): void {
    this.type.set(t);
    this.charger(0);
  }

  protected changerPrix(valeur: string | number | null): void {
    const prix = valeur === null || valeur === '' ? null : Number(valeur);
    this.prixMax.set(prix !== null && Number.isFinite(prix) && prix >= 0 ? prix : null);
    this.saisie.next();
  }

  protected changerRecherche(texte: string): void {
    this.recherche.set(texte);
    this.saisie.next();
  }

  protected reinitialiser(): void {
    this.villeId.set(null);
    this.type.set(null);
    this.prixMax.set(null);
    this.recherche.set('');
    this.charger(0);
  }

  protected charger(page: number): void {
    this.chargement.set(true);
    this.erreur.set(null);
    const filtres = {
      villeId: this.villeId(),
      type: this.type(),
      prixMax: this.prixMax(),
      recherche: this.recherche(),
    };
    // Une nouvelle recherche annule la précédente : une réponse tardive n'écrase jamais la plus récente.
    this.requete?.unsubscribe();
    this.requete = this.api.activites(filtres, page).subscribe({
      next: (p) => {
        this.activites.update((a) => (page === 0 ? p.content : [...a, ...p.content]));
        this.page.set(p.page.number);
        this.totalPages.set(p.page.totalPages);
        this.chargement.set(false);
      },
      error: (e: unknown) => {
        this.erreur.set(messageErreur(e, 'Impossible de charger les activités.'));
        this.chargement.set(false);
      },
    });
  }
}
