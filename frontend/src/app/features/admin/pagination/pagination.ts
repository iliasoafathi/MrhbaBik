import { Component, input, output } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';

/** Navigation entre les pages d'une liste d'administration. */
@Component({
  selector: 'app-pagination-admin',
  imports: [MatButtonModule, MatIconModule],
  template: `
    @if (total() > 1) {
      <nav aria-label="Pagination">
        <button
          mat-icon-button
          type="button"
          aria-label="Page précédente"
          [disabled]="page() === 0 || enCours()"
          (click)="changer.emit(page() - 1)"
        >
          <mat-icon>chevron_left</mat-icon>
        </button>
        <span class="texte-secondaire" aria-live="polite">Page {{ page() + 1 }} sur {{ total() }}</span>
        <button
          mat-icon-button
          type="button"
          aria-label="Page suivante"
          [disabled]="page() + 1 >= total() || enCours()"
          (click)="changer.emit(page() + 1)"
        >
          <mat-icon>chevron_right</mat-icon>
        </button>
      </nav>
    }
  `,
  styles: `
    nav {
      display: flex;
      align-items: center;
      justify-content: center;
      gap: var(--espace-2);
    }
  `,
})
export class PaginationAdmin {
  readonly page = input.required<number>();
  readonly total = input.required<number>();
  readonly enCours = input(false);
  readonly changer = output<number>();
}
