import { BreakpointObserver } from '@angular/cdk/layout';
import { Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatTooltipModule } from '@angular/material/tooltip';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { map } from 'rxjs';
import { AuthService } from './core/auth/auth.service';
import { SEUIL_ORDINATEUR } from './core/mise-en-page';

export { SEUIL_ORDINATEUR };

export interface EntreeNavigation {
  libelle: string;
  icone: string;
  lien: string;
  /** Entrée centrale mise en avant (Scanner). */
  principale?: boolean;
}

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, MatButtonModule, MatIconModule, MatTooltipModule],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {
  protected readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly ordinateur = toSignal(
    inject(BreakpointObserver)
      .observe(SEUIL_ORDINATEUR)
      .pipe(map((etat) => etat.matches)),
    { initialValue: false },
  );

  protected readonly entrees = computed<EntreeNavigation[]>(() => [
    { libelle: 'Accueil', icone: 'home', lien: '/' },
    this.auth.estAdmin()
      ? { libelle: 'Admin', icone: 'admin_panel_settings', lien: '/admin' }
      : { libelle: 'Planifier', icone: 'route', lien: '/planifier' },
    { libelle: 'Scanner', icone: 'photo_camera', lien: '/scanner', principale: true },
    { libelle: 'Explorer', icone: 'explore', lien: '/explorer' },
    this.auth.estConnecte()
      ? { libelle: 'Profil', icone: 'person', lien: '/profil' }
      : { libelle: 'Connexion', icone: 'login', lien: '/connexion' },
  ]);

  protected deconnexion(): void {
    this.auth.deconnexion();
    this.router.navigateByUrl('/connexion');
  }
}
