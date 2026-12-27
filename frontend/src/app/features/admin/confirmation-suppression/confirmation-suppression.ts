import { Component, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule } from '@angular/material/dialog';

export interface DonneesSuppression {
  titre: string;
  consequence?: string;
}

/** Confirmation avant de supprimer un contenu : se ferme sur true pour confirmer. */
@Component({
  selector: 'app-confirmation-suppression-contenu',
  imports: [MatDialogModule, MatButtonModule],
  template: `
    <h2 mat-dialog-title>Supprimer « {{ donnees.titre }} » ?</h2>
    <mat-dialog-content>
      <p>Cet élément sera définitivement supprimé. {{ donnees.consequence }}</p>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button type="button" [mat-dialog-close]="false" cdkFocusInitial>Annuler</button>
      <button mat-flat-button type="button" [mat-dialog-close]="true">Supprimer</button>
    </mat-dialog-actions>
  `,
})
export class ConfirmationSuppressionContenu {
  protected readonly donnees = inject<DonneesSuppression>(MAT_DIALOG_DATA);
}
