import { Component, OnInit, computed, inject, input, output, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import {
  AbstractControl,
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { messageErreur } from '../../../core/auth/auth.service';
import { AvisDto, AvisPublieDto, TEXTE_MAX, TEXTE_MIN } from '../avis.models';
import { AvisService } from '../avis.service';

/** Même règle que le serveur : les espaces autour du texte ne comptent pas. */
function longueurTexte(c: AbstractControl<string>): ValidationErrors | null {
  const n = c.value.trim().length;
  return n < TEXTE_MIN || n > TEXTE_MAX ? { longueur: true } : null;
}

/** Publication d'un avis (EF-29), ou modification du sien. */
@Component({
  selector: 'app-formulaire-avis',
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatProgressBarModule,
  ],
  templateUrl: './formulaire-avis.html',
  styleUrl: './formulaire-avis.scss',
})
export class FormulaireAvis implements OnInit {
  private readonly api = inject(AvisService);

  readonly lieuId = input.required<number>();
  /** Avis à modifier, ou null pour une publication. */
  readonly avis = input<AvisDto | null>(null);
  readonly publie = output<AvisPublieDto>();
  readonly annule = output<void>();

  protected readonly min = TEXTE_MIN;
  protected readonly max = TEXTE_MAX;
  protected readonly enCours = signal(false);
  protected readonly erreur = signal<string | null>(null);

  protected readonly formulaire = new FormGroup({
    note: new FormControl<number | null>(null, Validators.required),
    texte: new FormControl('', { nonNullable: true, validators: longueurTexte }),
  });
  private readonly valeur = toSignal(this.formulaire.valueChanges);
  protected readonly noteChoisie = computed(() => this.valeur()?.note ?? 0);
  protected readonly longueur = computed(() => (this.valeur()?.texte ?? '').trim().length);

  ngOnInit(): void {
    const avis = this.avis();
    if (avis) {
      this.formulaire.setValue({ note: avis.note, texte: avis.texte });
    }
  }

  protected valider(): void {
    const { note, texte } = this.formulaire.getRawValue();
    if (this.formulaire.invalid || note === null) {
      this.formulaire.markAllAsTouched();
      return;
    }
    if (this.enCours()) {
      return;
    }
    const requete = { note, texte: texte.trim() };
    const avis = this.avis();
    this.enCours.set(true);
    this.erreur.set(null);
    const envoi = avis
      ? this.api.modifier(avis.id, requete)
      : this.api.publier(this.lieuId(), requete);
    envoi.subscribe({
      next: (r) => {
        this.enCours.set(false);
        this.publie.emit(r);
      },
      error: (e: unknown) => {
        this.erreur.set(messageErreur(e, "Impossible d'enregistrer votre avis. Réessayez."));
        this.enCours.set(false);
      },
    });
  }
}
