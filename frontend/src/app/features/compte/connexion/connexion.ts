import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService, messageErreur } from '../../../core/auth/auth.service';

/** Page de retour après connexion : uniquement un chemin interne de l'application, sinon l'accueil. */
export function cheminInterne(retour: string | null): string {
  return retour && retour.startsWith('/') && !retour.startsWith('//') && !retour.includes('\\')
    ? retour
    : '/';
}

@Component({
  selector: 'app-connexion',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatIconModule,
    MatButtonModule,
    MatProgressBarModule,
  ],
  templateUrl: './connexion.html',
})
export class Connexion {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  /** Page à rouvrir après connexion (ex. voyage à sauvegarder), transmise aussi à l'inscription. */
  protected readonly retour = this.route.snapshot.queryParamMap.get('retour');
  protected readonly enCours = signal(false);
  protected readonly erreur = signal<string | null>(null);
  protected readonly motDePasseVisible = signal(false);

  protected readonly formulaire = inject(NonNullableFormBuilder).group({
    email: ['', [Validators.required, Validators.email]],
    motDePasse: ['', Validators.required],
  });

  protected valider(): void {
    if (this.formulaire.invalid) {
      this.formulaire.markAllAsTouched();
      return;
    }
    this.enCours.set(true);
    this.erreur.set(null);
    this.auth.connexion(this.formulaire.getRawValue()).subscribe({
      next: () =>
        this.router.navigateByUrl(
          !this.retour && this.auth.estAdmin() ? '/admin' : cheminInterne(this.retour),
        ),
      error: (e: unknown) => {
        this.erreur.set(messageErreur(e));
        this.enCours.set(false);
      },
    });
  }
}
