import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  AbstractControl,
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  ValidatorFn,
  Validators,
} from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { messageErreur } from '../../../core/auth/auth.service';
import { VilleDto } from '../../dashboard/dashboard.models';
import { ElementContenu, PartenaireDto, RequeteContenu } from '../admin.models';
import { AdminService } from '../admin.service';
import { Champ, Option, TypeContenu } from '../contenu.config';

export interface DonneesFormulaire {
  type: TypeContenu;
  element: ElementContenu | null;
  villes: VilleDto[];
  partenaires: PartenaireDto[];
}

type Valeur = string | number | null;

function texte(v: unknown): string {
  return typeof v === 'string' ? v.trim() : '';
}

function validateurs(c: Champ): ValidatorFn[] {
  const liste: ValidatorFn[] = [];
  if (c.obligatoire) {
    liste.push(Validators.required, (ctrl) =>
      typeof ctrl.value === 'string' && !ctrl.value.trim() ? { required: true } : null,
    );
  }
  if (c.max) {
    liste.push((ctrl) => (texte(ctrl.value).length > c.max! ? { maxlength: true } : null));
  }
  if (c.min !== undefined) {
    liste.push(Validators.min(c.min));
  }
  if (c.plafond !== undefined) {
    liste.push(Validators.max(c.plafond));
  }
  if (c.motif) {
    liste.push((ctrl) => {
      const t = texte(ctrl.value);
      return t && !c.motif!.test(t) ? { pattern: true } : null;
    });
  }
  return liste;
}

/** Création ou modification d'un élément de contenu (EF-31) ; se ferme sur l'élément enregistré. */
@Component({
  selector: 'app-formulaire-contenu',
  imports: [
    ReactiveFormsModule,
    MatDialogModule,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatIconModule,
  ],
  templateUrl: './formulaire-contenu.html',
  styleUrl: './formulaire-contenu.scss',
})
export class FormulaireContenu {
  protected readonly donnees = inject<DonneesFormulaire>(MAT_DIALOG_DATA);
  private readonly dialogue = inject<MatDialogRef<FormulaireContenu, ElementContenu>>(MatDialogRef);
  private readonly admin = inject(AdminService);

  protected readonly type = this.donnees.type;
  protected readonly enCours = signal(false);
  protected readonly erreur = signal<string | null>(null);
  protected readonly formulaire = new FormGroup<Record<string, FormControl<Valeur>>>({});

  constructor() {
    const existant = this.donnees.element as unknown as Record<string, Valeur> | null;
    for (const c of this.type.champs) {
      const initiale = existant ? (existant[c.cle] ?? null) : (c.defaut ?? null);
      this.formulaire.addControl(c.cle, new FormControl<Valeur>(initiale, validateurs(c)));
    }
    const fin = this.controle('dateFin');
    const debut = this.controle('dateDebut');
    if (fin && debut) {
      fin.addValidators((ctrl: AbstractControl) =>
        ctrl.value && debut.value && String(ctrl.value) < String(debut.value) ? { periode: true } : null,
      );
      debut.valueChanges.pipe(takeUntilDestroyed()).subscribe(() => fin.updateValueAndValidity());
    }
    if (!existant) {
      this.preRemplir();
    }
  }

  protected controle(cle: string): FormControl<Valeur> | undefined {
    return this.formulaire.controls[cle];
  }

  protected options(c: Champ): Option[] {
    if (c.type === 'ville') {
      return this.donnees.villes.map((v) => ({ valeur: v.id, libelle: v.nom }));
    }
    if (c.type === 'partenaire') {
      return this.donnees.partenaires.map((p) => ({ valeur: p.id, libelle: p.nom }));
    }
    return c.options ?? [];
  }

  protected estChoix(c: Champ): boolean {
    return c.type === 'choix' || c.type === 'ville' || c.type === 'partenaire';
  }

  protected typeInput(c: Champ): string {
    return { nombre: 'number', date: 'date', lien: 'url', tel: 'tel' }[c.type as string] ?? 'text';
  }

  protected message(c: Champ): string {
    const e = this.controle(c.cle)?.errors ?? {};
    if (e['required']) return 'Ce champ est obligatoire.';
    if (e['maxlength']) return `${c.max} caractères au maximum.`;
    if (e['min'] || e['max']) return `Valeur attendue entre ${c.min} et ${c.plafond}.`;
    if (e['pattern']) return c.erreurMotif ?? 'Format invalide.';
    if (e['periode']) return 'La date de fin doit suivre la date de début.';
    return 'Valeur invalide.';
  }

  protected enregistrer(): void {
    if (this.enCours()) {
      return;
    }
    if (this.formulaire.invalid) {
      this.formulaire.markAllAsTouched();
      return;
    }
    const valeurs: Record<string, Valeur> = {};
    for (const c of this.type.champs) {
      const v = this.formulaire.controls[c.cle].value;
      valeurs[c.cle] = typeof v === 'string' ? v.trim() || null : v;
    }
    const requete = valeurs as unknown as RequeteContenu;
    const element = this.donnees.element;
    this.enCours.set(true);
    this.erreur.set(null);
    this.dialogue.disableClose = true;
    const appel = element
      ? this.admin.modifier(this.type.ressource, element.id, requete)
      : this.admin.creer(this.type.ressource, requete);
    appel.subscribe({
      next: (enregistre) => this.dialogue.close(enregistre),
      error: (e: unknown) => {
        this.erreur.set(messageErreur(e, "L'enregistrement a échoué."));
        this.enCours.set(false);
        this.dialogue.disableClose = false;
      },
    });
  }

  /** À la création : coordonnées du centre de la ville et site du partenaire, tant qu'ils sont vides. */
  private preRemplir(): void {
    const latitude = this.controle('latitude');
    const longitude = this.controle('longitude');
    if (latitude && longitude) {
      this.controle('villeId')
        ?.valueChanges.pipe(takeUntilDestroyed())
        .subscribe((id) => {
          const v = this.donnees.villes.find((x) => x.id === id);
          if (v && !latitude.dirty && !longitude.dirty) {
            latitude.setValue(v.latitude);
            longitude.setValue(v.longitude);
          }
        });
    }
    const lien = this.controle('lienReservation');
    if (lien) {
      this.controle('partenaireId')
        ?.valueChanges.pipe(takeUntilDestroyed())
        .subscribe((id) => {
          const p = this.donnees.partenaires.find((x) => x.id === id);
          if (p?.siteWeb && !lien.dirty) {
            lien.setValue(p.siteWeb);
          }
        });
    }
  }
}
