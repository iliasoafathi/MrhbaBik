import { Component, computed, inject } from '@angular/core';
import { MatTabsModule } from '@angular/material/tabs';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';

/** Onglets du planning : « Nouveau voyage » pour tous, « Mes voyages » pour le voyageur connecté uniquement. */
@Component({
  selector: 'app-onglets-planning',
  imports: [MatTabsModule, RouterLink, RouterLinkActive],
  templateUrl: './onglets.html',
  styleUrl: './onglets.scss',
})
export class OngletsPlanning {
  private readonly auth = inject(AuthService);

  protected readonly voyageur = computed(() => this.auth.estConnecte() && !this.auth.estAdmin());
}
