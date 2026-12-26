import { Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { messageErreur } from '../../../core/auth/auth.service';
import { FicheMonument } from '../fiche/fiche';
import { FicheMonumentDto } from '../reconnaissance.models';
import { ReconnaissanceService } from '../reconnaissance.service';

/** Fiche d'un monument choisi manuellement (EF-27) ou ouvert depuis Explorer. */
@Component({
  selector: 'app-monument-detail',
  imports: [RouterLink, MatButtonModule, MatIconModule, FicheMonument],
  template: `
    <section class="section detail">
      <a mat-button [routerLink]="depuisExplorer ? '/explorer' : '/scanner'" class="retour">
        <mat-icon aria-hidden="true">arrow_back</mat-icon
        >{{ depuisExplorer ? 'Retour aux lieux' : 'Retour au scanner' }}
      </a>
      @if (erreur(); as message) {
        <div class="bloc-erreur">
          <p class="message erreur" role="alert">
            <mat-icon aria-hidden="true">error</mat-icon>{{ message }}
          </p>
          <button mat-stroked-button type="button" (click)="charger()">Réessayer</button>
        </div>
      } @else if (fiche(); as f) {
        <app-fiche-monument [fiche]="f" />
      } @else {
        <div class="squelette" aria-hidden="true"></div>
      }
    </section>
  `,
  styles: `
    .detail {
      max-width: 840px;
      margin: 0 auto;
    }
    .retour {
      align-self: flex-start;
    }
    .squelette {
      min-height: 320px;
    }
  `,
})
export class MonumentDetail implements OnInit {
  private readonly api = inject(ReconnaissanceService);
  private readonly route = inject(ActivatedRoute).snapshot;
  private readonly id = Number(this.route.paramMap.get('id'));
  protected readonly depuisExplorer = this.route.queryParamMap.get('depuis') === 'explorer';

  protected readonly fiche = signal<FicheMonumentDto | null>(null);
  protected readonly erreur = signal<string | null>(null);

  ngOnInit(): void {
    this.charger();
  }

  protected charger(): void {
    this.erreur.set(null);
    this.api.ficheMonument(this.id).subscribe({
      next: (f) => this.fiche.set(f),
      error: (e: unknown) =>
        this.erreur.set(messageErreur(e, 'Impossible de charger la fiche du monument.')),
    });
  }
}
