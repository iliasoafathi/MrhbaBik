import { Component, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule } from '@angular/material/dialog';

/** Confirmation avant de supprimer un voyage (EF-19) : se ferme sur true pour confirmer. */
@Component({
  selector: 'app-confirmation-suppression',
  imports: [MatDialogModule, MatButtonModule],
  template: `
    <h2 mat-dialog-title>Supprimer ce voyage ?</h2>
    <mat-dialog-content>
      <p>
        « {{ titre }} » sera définitivement supprimé de vos voyages. S'il était partagé, son lien ne
        fonctionnera plus.
      </p>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button type="button" [mat-dialog-close]="false" cdkFocusInitial>Annuler</button>
      <button mat-flat-button type="button" [mat-dialog-close]="true">Supprimer</button>
    </mat-dialog-actions>
  `,
})
export class ConfirmationSuppression {
  protected readonly titre = inject<{ titre: string }>(MAT_DIALOG_DATA).titre;
}
