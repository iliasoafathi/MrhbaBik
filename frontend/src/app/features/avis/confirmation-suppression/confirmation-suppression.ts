import { Component } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialogModule } from '@angular/material/dialog';

/** Confirmation avant de supprimer son avis (EF-30) : se ferme sur true pour confirmer. */
@Component({
  selector: 'app-confirmation-suppression-avis',
  imports: [MatDialogModule, MatButtonModule],
  template: `
    <h2 mat-dialog-title>Supprimer votre avis ?</h2>
    <mat-dialog-content>
      <p>Il sera définitivement supprimé. Vous pourrez en publier un nouveau sur ce lieu.</p>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button type="button" [mat-dialog-close]="false" cdkFocusInitial>Annuler</button>
      <button mat-flat-button type="button" [mat-dialog-close]="true">Supprimer</button>
    </mat-dialog-actions>
  `,
})
export class ConfirmationSuppressionAvis {}
