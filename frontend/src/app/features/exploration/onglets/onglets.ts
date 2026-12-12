import { Component, computed, inject } from '@angular/core';
import { MatTabsModule } from '@angular/material/tabs';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';

/** Onglets de l'exploration : Lieux et Activités pour tous, Favoris pour le voyageur connecté. */
@Component({
  selector: 'app-onglets-exploration',
  imports: [MatTabsModule, RouterLink, RouterLinkActive],
  template: `
    <nav mat-tab-nav-bar class="onglets" [tabPanel]="panneau" mat-stretch-tabs="false" aria-label="Explorer">
      <a mat-tab-link routerLink="/explorer" routerLinkActive #lieux="routerLinkActive"
         [routerLinkActiveOptions]="{ exact: true }" [active]="lieux.isActive">Lieux</a>
      <a mat-tab-link routerLink="/explorer/activites" routerLinkActive #activites="routerLinkActive"
         [active]="activites.isActive">Activités</a>
      @if (voyageur()) {
        <a mat-tab-link routerLink="/explorer/favoris" routerLinkActive #favoris="routerLinkActive"
           [active]="favoris.isActive">Favoris</a>
      }
    </nav>
    <mat-tab-nav-panel #panneau><ng-content /></mat-tab-nav-panel>
  `,
  styles: `
    :host {
      display: block;
    }
    .onglets {
      max-width: 1200px;
      margin: 0 auto var(--espace-3);
      background: transparent;
    }
  `,
})
export class OngletsExploration {
  private readonly auth = inject(AuthService);
  protected readonly voyageur = computed(() => this.auth.estConnecte() && !this.auth.estAdmin());
}
