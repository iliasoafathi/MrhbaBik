import { Component, computed, inject, input, signal } from '@angular/core';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatSelectModule } from '@angular/material/select';
import { RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';
import { messageErreur } from '../../../core/auth/auth.service';
import { VilleDto } from '../../dashboard/dashboard.models';
import { formaterDistance } from '../../exploration/exploration.models';
import { MonumentProcheDto } from '../reconnaissance.models';
import { ReconnaissanceService } from '../reconnaissance.service';

/** Recherche manuelle (EF-27) : monuments proposés par le serveur, ou tous ceux d'une autre ville. */
@Component({
  selector: 'app-choix-manuel',
  imports: [RouterLink, MatFormFieldModule, MatIconModule, MatSelectModule],
  templateUrl: './choix-manuel.html',
  styleUrl: './choix-manuel.scss',
})
export class ChoixManuel {
  readonly suggestions = input.required<MonumentProcheDto[]>();
  readonly villes = input.required<VilleDto[]>();

  private readonly api = inject(ReconnaissanceService);
  private requete?: Subscription;

  protected readonly formaterDistance = formaterDistance;
  protected readonly villeId = signal<number | null>(null);
  private readonly deLaVille = signal<MonumentProcheDto[] | null>(null);
  protected readonly erreur = signal<string | null>(null);
  protected readonly monuments = computed(() => this.deLaVille() ?? this.suggestions());
  protected readonly villeSansMonument = computed(() => this.deLaVille()?.length === 0);

  protected choisirVille(id: number): void {
    this.villeId.set(id);
    this.erreur.set(null);
    this.requete?.unsubscribe();
    this.requete = this.api.monumentsDeLaVille(id).subscribe({
      next: (m) => this.deLaVille.set(m),
      error: (e: unknown) =>
        this.erreur.set(messageErreur(e, 'Impossible de charger les monuments de cette ville.')),
    });
  }
}
