import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { ActivatedRoute, Router } from '@angular/router';
import { Subscription } from 'rxjs';
import { AuthService, messageErreur } from '../../../core/auth/auth.service';
import { BadgeSentiment, SENTIMENTS } from '../../../shared/badge-sentiment/badge-sentiment';
import { AvisDto, AvisPublieDto, ResumeAvisDto, Sentiment } from '../avis.models';
import { AvisService } from '../avis.service';
import { ConfirmationSuppressionAvis } from '../confirmation-suppression/confirmation-suppression';
import { Etoiles } from '../etoiles/etoiles';
import { FormulaireAvis } from '../formulaire-avis/formulaire-avis';

/**
 * Avis d'un lieu ou d'un monument (EF-28 à EF-30) : note moyenne, filtre par sentiment, et mon avis.
 * Un visiteur qui veut publier passe par la connexion puis revient sur la page du lieu, formulaire ouvert (?avis=1).
 */
@Component({
  selector: 'app-bloc-avis',
  imports: [
    DatePipe,
    DecimalPipe,
    MatButtonModule,
    MatIconModule,
    BadgeSentiment,
    Etoiles,
    FormulaireAvis,
  ],
  templateUrl: './bloc-avis.html',
  styleUrl: './bloc-avis.scss',
})
export class BlocAvis implements OnInit {
  private readonly api = inject(AvisService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly dialogue = inject(MatDialog);
  protected readonly auth = inject(AuthService);

  readonly lieuId = input.required<number>();
  /** Page du lieu, où revenir après la connexion. */
  readonly pageLieu = input.required<string>();

  protected readonly filtres: { code: Sentiment | null; libelle: string; icone: string }[] = [
    { code: null, libelle: 'Tous', icone: 'apps' },
    { code: 'POSITIF', ...SENTIMENTS.POSITIF },
    { code: 'NEUTRE', ...SENTIMENTS.NEUTRE },
    { code: 'NEGATIF', ...SENTIMENTS.NEGATIF },
  ];

  protected readonly resume = signal<ResumeAvisDto | null>(null);
  protected readonly avis = signal<AvisDto[]>([]);
  protected readonly monAvis = signal<AvisDto | null>(null);
  protected readonly filtre = signal<Sentiment | null>(null);
  protected readonly page = signal(0);
  private readonly totalPages = signal(0);
  protected readonly encorePlus = computed(() => this.page() + 1 < this.totalPages());

  protected readonly formulaireOuvert = signal(false);
  protected readonly chargement = signal(false);
  protected readonly suppression = signal(false);
  protected readonly erreur = signal<string | null>(null);
  protected readonly erreurAction = signal<string | null>(null);
  protected readonly confirmation = signal<string | null>(null);
  private requete?: Subscription;

  ngOnInit(): void {
    this.recharger();
    if (this.auth.estConnecte() && !this.auth.estAdmin()) {
      const ouvrir = this.route.snapshot.queryParamMap.get('avis') === '1';
      this.api.monAvis(this.lieuId()).subscribe({
        next: (a) => {
          this.monAvis.set(a);
          if (ouvrir) {
            this.formulaireOuvert.set(true);
          }
        },
        error: (e: unknown) =>
          this.erreurAction.set(messageErreur(e, 'Impossible de charger votre avis.')),
      });
    }
  }

  protected recharger(): void {
    this.api.resume(this.lieuId()).subscribe({
      next: (r) => this.resume.set(r),
      error: () => this.resume.set(null), // la liste affiche déjà l'erreur
    });
    this.charger(0);
  }

  protected choisirFiltre(sentiment: Sentiment | null): void {
    this.filtre.set(sentiment);
    this.avis.set([]);
    this.charger(0);
  }

  protected charger(page: number): void {
    this.chargement.set(true);
    this.erreur.set(null);
    // Un nouveau filtre annule la recherche précédente : une réponse tardive n'écrase pas la plus récente.
    this.requete?.unsubscribe();
    this.requete = this.api.avis(this.lieuId(), this.filtre(), page).subscribe({
      next: (p) => {
        this.avis.update((l) => (page === 0 ? p.content : [...l, ...p.content]));
        this.page.set(p.page.number);
        this.totalPages.set(p.page.totalPages);
        this.chargement.set(false);
      },
      error: (e: unknown) => {
        this.erreur.set(messageErreur(e, 'Impossible de charger les avis.'));
        this.chargement.set(false);
      },
    });
  }

  protected ouvrirFormulaire(): void {
    if (this.auth.token === null) {
      this.router.navigate(['/connexion'], {
        queryParams: { retour: `${this.pageLieu()}?avis=1` },
      });
      return;
    }
    this.confirmation.set(null);
    this.erreurAction.set(null);
    this.formulaireOuvert.set(true);
  }

  protected avisPublie({ avis, resume }: AvisPublieDto): void {
    this.confirmation.set(
      this.monAvis() ? 'Votre avis a été modifié.' : 'Votre avis a été publié. Merci !',
    );
    this.monAvis.set(avis);
    this.resume.set(resume);
    this.formulaireOuvert.set(false);
    this.filtre.set(null);
    this.charger(0);
  }

  protected supprimer(avis: AvisDto): void {
    this.confirmation.set(null);
    this.erreurAction.set(null);
    this.dialogue
      .open(ConfirmationSuppressionAvis)
      .afterClosed()
      .subscribe((confirme) => {
        if (confirme === true) {
          this.confirmerSuppression(avis);
        }
      });
  }

  private confirmerSuppression(avis: AvisDto): void {
    this.suppression.set(true);
    this.api.supprimer(avis.id).subscribe({
      next: () => {
        this.suppression.set(false);
        this.monAvis.set(null);
        this.filtre.set(null);
        this.confirmation.set('Votre avis a été supprimé.');
        this.recharger();
      },
      error: (e: unknown) => {
        this.suppression.set(false);
        this.erreurAction.set(messageErreur(e, 'Impossible de supprimer votre avis.'));
      },
    });
  }
}
