import { Component } from '@angular/core';
import { MatTabsModule } from '@angular/material/tabs';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

/** Coquille de l'espace d'administration. */
@Component({
  selector: 'app-espace-admin',
  imports: [MatTabsModule, RouterLink, RouterLinkActive, RouterOutlet],
  template: `
    <h1 class="titre-ecran">Administration</h1>
    <nav mat-tab-nav-bar [tabPanel]="panneau" mat-stretch-tabs="false" aria-label="Administration">
      @for (o of onglets; track o.lien) {
        <a mat-tab-link [routerLink]="o.lien" routerLinkActive #actif="routerLinkActive" [active]="actif.isActive">{{
          o.libelle
        }}</a>
      }
    </nav>
    <mat-tab-nav-panel #panneau><router-outlet /></mat-tab-nav-panel>
  `,
  styles: `
    :host {
      display: block;
      max-width: var(--largeur-max);
      margin: 0 auto;
    }
    nav {
      margin: var(--espace-1) 0 var(--espace-3);
      background: transparent;
    }
  `,
})
export class EspaceAdmin {
  protected readonly onglets = [
    { lien: '/admin/contenu', libelle: 'Contenu' },
    { lien: '/admin/avis', libelle: 'Avis' },
    { lien: '/admin/statistiques', libelle: 'Statistiques' },
  ];
}
