import { BreakpointObserver } from '@angular/cdk/layout';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import {
  FormControl,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { MatStepperModule } from '@angular/material/stepper';
import { ActivatedRoute, Router } from '@angular/router';
import { map } from 'rxjs';
import { SEUIL_ORDINATEUR } from '../../../core/mise-en-page';
import { DEVISES, Devise } from '../../../core/auth/auth.models';
import { AuthService, messageErreur } from '../../../core/auth/auth.service';
import { VilleDto } from '../../dashboard/dashboard.models';
import {
  COMPAGNONS,
  CriteresVoyageRequest,
  STANDINGS,
  Standing,
  THEMATIQUES,
  Thematique,
  TypeCompagnon,
  VoyageGenereDto,
} from '../planning.models';
import { PlanningService } from '../planning.service';
import { Resultat } from '../resultat/resultat';
import { OngletsPlanning } from '../onglets/onglets';
import { memoriserBrouillon, reprendreBrouillon } from '../brouillon-voyage';

export const DUREE_MIN = 1;
export const DUREE_MAX = 14;

/** Au moins un jour par ville : la durée minimale dépend du nombre d'étapes. */
export function dureeMinimale(nombreEtapes: number): number {
  return Math.min(DUREE_MAX, Math.max(DUREE_MIN, nombreEtapes + 1));
}

/** « 7 jours, 6 nuits » ; « 1 jour » pour une journée. */
export function resumeDuree(jours: number): string {
  if (jours <= 1) {
    return '1 jour';
  }
  const nuits = jours - 1;
  return `${jours} jours, ${nuits} nuit${nuits > 1 ? 's' : ''}`;
}

/**
 * Parcours en 3 étapes (EF-12 à EF-14), affichage du programme généré (EF-15 à EF-17) et sauvegarde (EF-18).
 * Un visiteur ne voit qu'un aperçu flouté du programme : le voyage est gardé en sessionStorage pendant
 * l'inscription ou la connexion, puis affiché en clair au retour.
 */
@Component({
  selector: 'app-planifier',
  imports: [
    ReactiveFormsModule,
    MatStepperModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatButtonModule,
    MatIconModule,
    MatProgressBarModule,
    Resultat,
    OngletsPlanning,
  ],
  templateUrl: './planifier.html',
  styleUrl: './planifier.scss',
})
export class Planifier implements OnInit {
  private readonly planning = inject(PlanningService);
  protected readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly fb = inject(NonNullableFormBuilder);

  protected readonly thematiques = THEMATIQUES;
  protected readonly standings = STANDINGS;
  protected readonly compagnons = COMPAGNONS;
  protected readonly devises = DEVISES;
  protected readonly dureeMax = DUREE_MAX;

  protected readonly ordinateur = toSignal(
    inject(BreakpointObserver)
      .observe(SEUIL_ORDINATEUR)
      .pipe(map((e) => e.matches)),
    { initialValue: false },
  );

  protected readonly villes = signal<VilleDto[]>([]);
  protected readonly chargementVilles = signal(true);
  protected readonly erreurVilles = signal<string | null>(null);
  protected readonly generation = signal(false);
  protected readonly erreur = signal<string | null>(null);
  protected readonly voyage = signal<VoyageGenereDto | null>(null);
  /** Critères du voyage affiché : la sauvegarde les renvoie au serveur, qui régénère le voyage. */
  private readonly criteresVoyage = signal<CriteresVoyageRequest | null>(null);
  protected readonly sauvegardeEnCours = signal(false);
  protected readonly erreurSauvegarde = signal<string | null>(null);
  /** L'administrateur ne planifie pas de voyage pour lui-même. */
  protected readonly peutSauvegarder = computed(() => !this.auth.estAdmin());

  protected readonly destination = this.fb.group({
    destinationPrincipaleId: new FormControl<number | null>(null, Validators.required),
    etapeIds: this.fb.control<number[]>([]),
  });
  protected readonly duree = this.fb.group({
    dureeJours: this.fb.control(3, [
      Validators.required,
      Validators.min(DUREE_MIN),
      Validators.max(DUREE_MAX),
    ]),
  });
  protected readonly style = this.fb.group({
    devise: this.fb.control<Devise>(
      this.auth.utilisateur()?.devisePreferee ?? 'MAD',
      Validators.required,
    ),
    standing: this.fb.control<Standing>('STANDARD', Validators.required),
    compagnons: this.fb.control<TypeCompagnon>('COUPLE', Validators.required),
    thematiques: this.fb.control<Thematique[]>([], Validators.required),
    budgetGlobal: new FormControl<number | null>(null, [Validators.required, Validators.min(1)]),
  });

  private readonly etapes = toSignal(this.destination.controls.etapeIds.valueChanges, {
    initialValue: [],
  });
  private readonly principale = toSignal(
    this.destination.controls.destinationPrincipaleId.valueChanges,
    {
      initialValue: null,
    },
  );
  protected readonly jours = toSignal(this.duree.controls.dureeJours.valueChanges, {
    initialValue: 3,
  });
  protected readonly dureeMin = computed(() => dureeMinimale(this.etapes().length));
  protected readonly resumeDuree = computed(() => resumeDuree(this.jours()));
  /** Villes proposables comme étapes : toutes sauf la destination principale. */
  protected readonly villesEtapes = computed(() =>
    this.villes().filter((v) => v.id !== this.principale()),
  );
  protected readonly nomsEtapes = computed(() =>
    this.etapes().map((id) => this.villes().find((v) => v.id === id)?.nom ?? ''),
  );

  constructor() {
    // Une ville ne peut pas être à la fois destination principale et étape.
    this.destination.controls.destinationPrincipaleId.valueChanges.subscribe((id) => {
      const etapes = this.destination.controls.etapeIds.value;
      if (id !== null && etapes.includes(id)) {
        this.destination.controls.etapeIds.setValue(etapes.filter((e) => e !== id));
      }
    });
    // Au moins un jour par ville.
    this.destination.controls.etapeIds.valueChanges.subscribe((etapes) => {
      const min = dureeMinimale(etapes.length);
      if (this.duree.controls.dureeJours.value < min) {
        this.duree.controls.dureeJours.setValue(min);
      }
    });
  }

  ngOnInit(): void {
    this.chargerVilles();
    this.reprendre();
  }

  /** Retour de la connexion : réaffiche le voyage généré et termine la sauvegarde demandée. */
  private reprendre(): void {
    const brouillon = reprendreBrouillon();
    if (!brouillon) {
      return;
    }
    this.restaurerCriteres(brouillon.criteres);
    this.criteresVoyage.set(brouillon.criteres);
    this.voyage.set(brouillon.voyage);
    this.garderPourVisiteur();
    if (
      this.route.snapshot.queryParamMap.has('sauvegarder') &&
      this.auth.token !== null &&
      this.peutSauvegarder()
    ) {
      this.enregistrer(brouillon.criteres);
    }
  }

  private restaurerCriteres(c: CriteresVoyageRequest): void {
    this.destination.setValue({
      destinationPrincipaleId: c.destinationPrincipaleId,
      etapeIds: c.etapeIds,
    });
    this.duree.setValue({ dureeJours: c.dureeJours });
    this.style.setValue({
      devise: c.devise,
      standing: c.standing,
      compagnons: c.compagnons,
      thematiques: c.thematiques,
      budgetGlobal: c.budgetGlobal,
    });
  }

  protected chargerVilles(): void {
    this.chargementVilles.set(true);
    this.erreurVilles.set(null);
    this.planning.villes().subscribe({
      next: (v) => {
        this.villes.set(v);
        this.chargementVilles.set(false);
      },
      error: (e: unknown) => {
        this.erreurVilles.set(messageErreur(e, 'Impossible de charger les villes.'));
        this.chargementVilles.set(false);
      },
    });
  }

  /** L'ordre de sélection des étapes donne l'ordre du voyage. */
  protected basculerEtape(id: number): void {
    const etapes = this.destination.controls.etapeIds.value;
    this.destination.controls.etapeIds.setValue(
      etapes.includes(id) ? etapes.filter((e) => e !== id) : [...etapes, id],
    );
  }

  protected etapeChoisie(id: number): boolean {
    return this.etapes().includes(id);
  }

  protected ordreEtape(id: number): number {
    return this.etapes().indexOf(id) + 1;
  }

  protected changerDuree(delta: number): void {
    const valeur = this.duree.controls.dureeJours.value + delta;
    this.duree.controls.dureeJours.setValue(Math.min(DUREE_MAX, Math.max(this.dureeMin(), valeur)));
  }

  protected basculerThematique(t: Thematique): void {
    const c = this.style.controls.thematiques;
    c.setValue(c.value.includes(t) ? c.value.filter((x) => x !== t) : [...c.value, t]);
    c.markAsTouched();
  }

  protected thematiqueChoisie(t: Thematique): boolean {
    return this.style.controls.thematiques.value.includes(t);
  }

  protected generer(): void {
    if (this.destination.invalid || this.duree.invalid || this.style.invalid) {
      this.style.markAllAsTouched();
      return;
    }
    const d = this.destination.getRawValue();
    const s = this.style.getRawValue();
    const criteres: CriteresVoyageRequest = {
      destinationPrincipaleId: d.destinationPrincipaleId!,
      etapeIds: d.etapeIds,
      dureeJours: this.duree.controls.dureeJours.value,
      devise: s.devise,
      standing: s.standing,
      compagnons: s.compagnons,
      thematiques: s.thematiques,
      budgetGlobal: s.budgetGlobal!,
    };
    this.generation.set(true);
    this.erreur.set(null);
    this.planning.generer(criteres).subscribe({
      next: (v) => {
        this.voyage.set(v);
        this.criteresVoyage.set(criteres);
        this.garderPourVisiteur();
        this.erreurSauvegarde.set(null);
        this.generation.set(false);
        window.scrollTo({ top: 0 });
      },
      error: (e: unknown) => {
        this.erreur.set(messageErreur(e, "Impossible de générer l'itinéraire."));
        this.generation.set(false);
      },
    });
  }

  /** Inscription ou connexion depuis l'aperçu flouté, puis retour au programme. */
  protected rejoindre(page: '/inscription' | '/connexion'): void {
    this.garderPourVisiteur();
    this.router.navigate([page], { queryParams: { retour: '/planifier' } });
  }

  /** Garde le voyage d'un visiteur, même s'il passe par l'entrée « Connexion » de la navigation. */
  private garderPourVisiteur(): void {
    const criteres = this.criteresVoyage();
    const voyage = this.voyage();
    if (criteres && voyage && this.auth.token === null) {
      memoriserBrouillon({ criteres, voyage });
    }
  }

  /** EF-18 : authentification requise ; si la session a expiré, connexion sans perdre le voyage. */
  protected sauvegarder(): void {
    const criteres = this.criteresVoyage();
    const voyage = this.voyage();
    if (!criteres || !voyage) {
      return;
    }
    if (this.auth.token === null) {
      memoriserBrouillon({ criteres, voyage });
      this.router.navigate(['/connexion'], { queryParams: { retour: '/planifier?sauvegarder=1' } });
      return;
    }
    this.enregistrer(criteres);
  }

  /** Affiche ensuite la version renvoyée par l'API, qui fait foi si les données ont changé entre-temps. */
  private enregistrer(criteres: CriteresVoyageRequest): void {
    this.sauvegardeEnCours.set(true);
    this.erreurSauvegarde.set(null);
    this.planning.sauvegarder(criteres).subscribe({
      next: (v) =>
        this.router.navigate(['/planifier/mes-voyages', v.id], {
          state: { voyage: v, nouveau: true },
        }),
      error: (e: unknown) => {
        this.erreurSauvegarde.set(messageErreur(e, 'Impossible de sauvegarder le voyage.'));
        this.sauvegardeEnCours.set(false);
      },
    });
  }

  /** Retour au formulaire, critères conservés. */
  protected modifier(): void {
    reprendreBrouillon();
    this.voyage.set(null);
  }
}
