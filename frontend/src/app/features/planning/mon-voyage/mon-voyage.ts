import { Clipboard } from '@angular/cdk/clipboard';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatSnackBar } from '@angular/material/snack-bar';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { filter, switchMap } from 'rxjs';
import { messageErreur } from '../../../core/auth/auth.service';
import { ConfirmationSuppression } from '../confirmation-suppression/confirmation-suppression';
import { OngletsPlanning } from '../onglets/onglets';
import { VoyageSauvegardeDto } from '../planning.models';
import { PlanningService, urlPartage } from '../planning.service';
import { Resultat } from '../resultat/resultat';

/** État transmis par la sauvegarde : la version renvoyée par l'API, affichée sans nouvel appel. */
interface EtatNavigation {
  voyage?: VoyageSauvegardeDto;
  nouveau?: boolean;
}

/** Détail d'un voyage sauvegardé (EF-19) : programme complet, partage par lien et suppression avec confirmation. */
@Component({
  selector: 'app-mon-voyage',
  imports: [RouterLink, MatButtonModule, MatIconModule, Resultat, OngletsPlanning],
  templateUrl: './mon-voyage.html',
  styleUrl: './mon-voyage.scss',
})
export class MonVoyage implements OnInit {
  private readonly planning = inject(PlanningService);
  private readonly router = inject(Router);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);
  private readonly clipboard = inject(Clipboard);
  private readonly id = Number(inject(ActivatedRoute).snapshot.paramMap.get('id'));

  protected readonly voyage = signal<VoyageSauvegardeDto | null>(null);
  protected readonly chargement = signal(true);
  protected readonly erreur = signal<string | null>(null);
  protected readonly introuvable = signal(false);
  protected readonly nouveau = signal(false);
  protected readonly actionEnCours = signal(false);
  protected readonly lien = computed(() => {
    const l = this.voyage()?.lienPartage;
    return l ? urlPartage(l) : null;
  });

  ngOnInit(): void {
    const etat = (history.state ?? {}) as EtatNavigation;
    if (etat.voyage?.id === this.id) {
      this.voyage.set(etat.voyage);
      this.nouveau.set(etat.nouveau === true);
      this.chargement.set(false);
      return;
    }
    this.charger();
  }

  protected charger(): void {
    this.chargement.set(true);
    this.erreur.set(null);
    this.planning.consulter(this.id).subscribe({
      next: (v) => {
        this.voyage.set(v);
        this.chargement.set(false);
      },
      error: (e: unknown) => {
        this.introuvable.set(e instanceof HttpErrorResponse && e.status === 404);
        this.erreur.set(messageErreur(e, 'Impossible de charger ce voyage.'));
        this.chargement.set(false);
      },
    });
  }

  /** Crée le lien au premier partage (le même ensuite) et le copie. */
  protected partager(): void {
    this.actionEnCours.set(true);
    this.planning.partager(this.id).subscribe({
      next: ({ lienPartage }) => {
        this.voyage.update((v) => (v ? { ...v, estPartage: true, lienPartage } : v));
        this.actionEnCours.set(false);
        this.copier();
      },
      error: (e: unknown) => {
        this.actionEnCours.set(false);
        this.snackBar.open(messageErreur(e, 'Impossible de partager ce voyage.'), 'OK', {
          duration: 5000,
        });
      },
    });
  }

  protected copier(): void {
    const lien = this.lien();
    if (lien) {
      const copie = this.clipboard.copy(lien);
      this.snackBar.open(copie ? 'Lien copié.' : 'Copiez le lien affiché.', undefined, {
        duration: 3000,
      });
    }
  }

  protected supprimer(): void {
    const v = this.voyage();
    if (!v) {
      return;
    }
    this.dialog
      .open(ConfirmationSuppression, { data: { titre: v.programme.titre }, autoFocus: 'dialog' })
      .afterClosed()
      .pipe(
        filter((confirme) => confirme === true),
        switchMap(() => {
          this.actionEnCours.set(true);
          return this.planning.supprimer(this.id);
        }),
      )
      .subscribe({
        next: () => {
          this.snackBar.open('Voyage supprimé.', undefined, { duration: 3000 });
          this.router.navigate(['/planifier/mes-voyages']);
        },
        error: (e: unknown) => {
          this.actionEnCours.set(false);
          this.snackBar.open(messageErreur(e, 'Impossible de supprimer ce voyage.'), 'OK', {
            duration: 5000,
          });
        },
      });
  }
}
