import { Component, inject, signal } from '@angular/core';
import {
  FormControl,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { DEVISES, Devise } from '../../../core/auth/auth.models';
import { AuthService, messageErreur } from '../../../core/auth/auth.service';
import { cheminInterne } from '../connexion/connexion';

@Component({
  selector: 'app-inscription',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatIconModule,
    MatSelectModule,
    MatButtonModule,
    MatProgressBarModule,
  ],
  templateUrl: './inscription.html',
})
export class Inscription {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  /** Page à rouvrir après l'inscription (ex. voyage à sauvegarder). */
  protected readonly retour = inject(ActivatedRoute).snapshot.queryParamMap.get('retour');

  protected readonly devises = DEVISES;
  protected readonly enCours = signal(false);
  protected readonly erreur = signal<string | null>(null);
  protected readonly motDePasseVisible = signal(false);

  protected readonly formulaire = inject(NonNullableFormBuilder).group({
    nom: ['', [Validators.required, Validators.maxLength(100)]],
    prenom: ['', [Validators.required, Validators.maxLength(100)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(255)]],
    motDePasse: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]],
    langue: ['fr'],
    devisePreferee: new FormControl<Devise | null>('MAD'),
  });

  protected valider(): void {
    if (this.formulaire.invalid) {
      this.formulaire.markAllAsTouched();
      return;
    }
    this.enCours.set(true);
    this.erreur.set(null);
    const valeurs = this.formulaire.getRawValue();
    this.auth.inscription({ ...valeurs, langue: valeurs.langue || null }).subscribe({
      next: () => this.router.navigateByUrl(cheminInterne(this.retour)),
      error: (e: unknown) => {
        this.erreur.set(messageErreur(e));
        this.enCours.set(false);
      },
    });
  }
}
