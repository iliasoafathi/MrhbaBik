import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormControl, NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { DEVISES, Devise, ProfilDto } from '../../../core/auth/auth.models';
import { Router, RouterLink } from '@angular/router';
import { AuthService, messageErreur } from '../../../core/auth/auth.service';
import { ProfilService } from '../profil.service';

@Component({
  selector: 'app-profil',
  imports: [
    DatePipe,
    RouterLink,
    ReactiveFormsModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatIconModule,
    MatSelectModule,
    MatButtonModule,
    MatProgressBarModule,
  ],
  templateUrl: './profil.html',
  styleUrl: './profil.scss',
})
export class Profil implements OnInit {
  private readonly profilService = inject(ProfilService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly devises = DEVISES;
  protected readonly profil = signal<ProfilDto | null>(null);
  protected readonly chargement = signal(true);
  protected readonly enregistrement = signal(false);
  protected readonly erreur = signal<string | null>(null);
  protected readonly succes = signal(false);
  protected readonly initiales = computed(() => {
    const p = this.profil();
    return p ? `${p.prenom.charAt(0)}${p.nom.charAt(0)}`.toUpperCase() : '';
  });

  protected readonly formulaire = inject(NonNullableFormBuilder).group({
    nom: ['', [Validators.required, Validators.maxLength(100)]],
    prenom: ['', [Validators.required, Validators.maxLength(100)]],
    langue: new FormControl<string | null>(null),
    devisePreferee: new FormControl<Devise | null>(null),
  });

  ngOnInit(): void {
    this.charger();
  }

  protected charger(): void {
    this.chargement.set(true);
    this.erreur.set(null);
    this.profilService.consulter().subscribe({
      next: (p) => {
        this.afficher(p);
        this.chargement.set(false);
      },
      error: (e: unknown) => {
        this.erreur.set(messageErreur(e, 'Impossible de charger le profil.'));
        this.chargement.set(false);
      },
    });
  }

  protected enregistrer(): void {
    if (this.formulaire.invalid) {
      this.formulaire.markAllAsTouched();
      return;
    }
    this.enregistrement.set(true);
    this.erreur.set(null);
    this.succes.set(false);
    this.profilService.modifier(this.formulaire.getRawValue()).subscribe({
      next: (p) => {
        this.afficher(p);
        this.enregistrement.set(false);
        this.succes.set(true);
      },
      error: (e: unknown) => {
        this.erreur.set(messageErreur(e));
        this.enregistrement.set(false);
      },
    });
  }

  protected deconnexion(): void {
    this.auth.deconnexion();
    this.router.navigateByUrl('/connexion');
  }

  private afficher(p: ProfilDto): void {
    this.profil.set(p);
    this.formulaire.reset({
      nom: p.nom,
      prenom: p.prenom,
      langue: p.langue,
      devisePreferee: p.devisePreferee,
    });
  }
}
