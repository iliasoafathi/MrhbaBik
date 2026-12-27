import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Subject, Subscription, debounceTime, forkJoin } from 'rxjs';
import { messageErreur } from '../../../core/auth/auth.service';
import { VilleDto } from '../../dashboard/dashboard.models';
import { ElementContenu, PartenaireDto } from '../admin.models';
import { AdminService } from '../admin.service';
import {
  ConfirmationSuppressionContenu,
  DonneesSuppression,
} from '../confirmation-suppression/confirmation-suppression';
import { TYPES_CONTENU, TypeContenu, typeContenu } from '../contenu.config';
import { DonneesFormulaire, FormulaireContenu } from '../formulaire-contenu/formulaire-contenu';
import { PaginationAdmin } from '../pagination/pagination';

/** Gestion du contenu touristique (EF-31). */
@Component({
  selector: 'app-contenu-admin',
  imports: [
    RouterLink,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatSelectModule,
    PaginationAdmin,
  ],
  templateUrl: './contenu.html',
  styleUrl: './contenu.scss',
})
export class ContenuAdmin {
  private readonly admin = inject(AdminService);
  private readonly dialogue = inject(MatDialog);
  private readonly rechercheSaisie = new Subject<string>();
  private abonnement?: Subscription;

  protected readonly types = TYPES_CONTENU;
  protected readonly type = signal<TypeContenu>(TYPES_CONTENU[0]);
  protected readonly villes = signal<VilleDto[]>([]);
  protected readonly partenaires = signal<PartenaireDto[]>([]);
  protected readonly referentielsPrets = signal(false);
  protected readonly erreurReferentiels = signal<string | null>(null);

  protected readonly recherche = signal('');
  protected readonly villeId = signal<number | null>(null);
  protected readonly elements = signal<ElementContenu[]>([]);
  protected readonly page = signal(0);
  protected readonly totalPages = signal(0);
  protected readonly total = signal(0);
  protected readonly chargement = signal(true);
  protected readonly erreur = signal<string | null>(null);
  protected readonly succes = signal<string | null>(null);
  protected readonly erreurAction = signal<string | null>(null);
  protected readonly suppression = signal(false);
  protected readonly filtre = computed(() => !!this.recherche().trim() || this.villeId() !== null);

  constructor() {
    inject(DestroyRef).onDestroy(() => this.abonnement?.unsubscribe());
    this.rechercheSaisie.pipe(debounceTime(300), takeUntilDestroyed()).subscribe(() => this.charger(0));
    inject(ActivatedRoute)
      .paramMap.pipe(takeUntilDestroyed())
      .subscribe((params) => {
        this.type.set(typeContenu(params.get('ressource')) ?? TYPES_CONTENU[0]);
        this.recherche.set('');
        this.villeId.set(null);
        this.succes.set(null);
        this.erreurAction.set(null);
        this.elements.set([]);
        this.charger(0);
      });
    this.chargerReferentiels();
  }

  protected chargerReferentiels(): void {
    this.erreurReferentiels.set(null);
    forkJoin({ villes: this.admin.villes(), partenaires: this.admin.partenaires() }).subscribe({
      next: ({ villes, partenaires }) => {
        this.villes.set(villes);
        this.partenaires.set(partenaires);
        this.referentielsPrets.set(true);
      },
      error: (e: unknown) =>
        this.erreurReferentiels.set(messageErreur(e, 'Impossible de charger les villes et les partenaires.')),
    });
  }

  protected charger(page = this.page()): void {
    this.abonnement?.unsubscribe();
    this.chargement.set(true);
    this.erreur.set(null);
    this.abonnement = this.admin
      .lister(this.type().ressource, { recherche: this.recherche(), villeId: this.villeId(), page })
      .subscribe({
        next: (r) => {
          if (r.content.length === 0 && page > 0) {
            this.charger(Math.max(r.page.totalPages - 1, 0));
            return;
          }
          this.elements.set(r.content);
          this.page.set(r.page.number);
          this.totalPages.set(r.page.totalPages);
          this.total.set(r.page.totalElements);
          this.chargement.set(false);
        },
        error: (e: unknown) => {
          this.erreur.set(messageErreur(e, 'Impossible de charger le contenu.'));
          this.chargement.set(false);
        },
      });
  }

  protected changerRecherche(valeur: string): void {
    this.recherche.set(valeur);
    this.rechercheSaisie.next(valeur);
  }

  protected changerVille(id: number | null): void {
    this.villeId.set(id);
    this.charger(0);
  }

  protected effacerFiltres(): void {
    this.recherche.set('');
    this.villeId.set(null);
    this.charger(0);
  }

  protected ouvrir(element: ElementContenu | null): void {
    const data: DonneesFormulaire = {
      type: this.type(),
      element,
      villes: this.villes(),
      partenaires: this.partenaires(),
    };
    this.dialogue
      .open<FormulaireContenu, DonneesFormulaire, ElementContenu>(FormulaireContenu, {
        data,
        width: '760px',
        maxWidth: 'calc(100vw - 32px)',
      })
      .afterClosed()
      .subscribe((enregistre) => {
        if (enregistre) {
          this.erreurAction.set(null);
          this.succes.set(`« ${data.type.titre(enregistre)} » a été enregistré.`);
          this.charger();
        }
      });
  }

  protected supprimer(element: ElementContenu): void {
    const type = this.type();
    const titre = type.titre(element);
    this.dialogue
      .open<ConfirmationSuppressionContenu, DonneesSuppression, boolean>(ConfirmationSuppressionContenu, {
        data: { titre, consequence: type.consequence },
      })
      .afterClosed()
      .subscribe((confirme) => {
        if (confirme !== true) {
          return;
        }
        this.suppression.set(true);
        this.succes.set(null);
        this.erreurAction.set(null);
        this.admin.supprimer(type.ressource, element.id).subscribe({
          next: () => {
            this.suppression.set(false);
            this.succes.set(`« ${titre} » a été supprimé.`);
            this.charger();
          },
          error: (e: unknown) => {
            this.suppression.set(false);
            this.erreurAction.set(messageErreur(e, 'La suppression a échoué.'));
          },
        });
      });
  }
}
