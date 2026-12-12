import { Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { messageErreur } from '../../../core/auth/auth.service';
import { VoyageGenereDto } from '../planning.models';
import { PlanningService } from '../planning.service';
import { Resultat } from '../resultat/resultat';

/** Voyage ouvert par son lien public (EF-19) : lecture seule, sans connexion. */
@Component({
  selector: 'app-voyage-partage',
  imports: [RouterLink, MatButtonModule, MatIconModule, Resultat],
  templateUrl: './voyage-partage.html',
})
export class VoyagePartage implements OnInit {
  private readonly planning = inject(PlanningService);
  private readonly lien = inject(ActivatedRoute).snapshot.paramMap.get('lien') ?? '';

  protected readonly voyage = signal<VoyageGenereDto | null>(null);
  protected readonly chargement = signal(true);
  protected readonly erreur = signal<string | null>(null);

  ngOnInit(): void {
    this.planning.consulterPartage(this.lien).subscribe({
      next: (v) => {
        this.voyage.set(v);
        this.chargement.set(false);
      },
      error: (e: unknown) => {
        this.erreur.set(
          messageErreur(e, "Ce lien de partage n'existe pas ou n'est plus disponible."),
        );
        this.chargement.set(false);
      },
    });
  }
}
