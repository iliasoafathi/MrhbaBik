import { Component, input } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';

/** Note de 1 à 5 en étoiles, lue « Note : 4 sur 5 » par un lecteur d'écran. */
@Component({
  selector: 'app-etoiles',
  imports: [MatIconModule],
  template: `<span class="etoiles" role="img" [attr.aria-label]="'Note : ' + note() + ' sur 5'">
    @for (n of [1, 2, 3, 4, 5]; track n) {
      <mat-icon aria-hidden="true" [class.pleine]="n <= note()">star</mat-icon>
    }
  </span>`,
  styles: `
    .etoiles {
      display: inline-flex;
      color: var(--c-sable);
    }
    .mat-icon {
      width: 20px;
      height: 20px;
      font-size: 20px;
    }
    .pleine {
      font-variation-settings: 'FILL' 1;
    }
  `,
})
export class Etoiles {
  readonly note = input.required<number>();
}
