import { Component, input } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';
import { SuggestionDto } from '../dashboard.models';

/** Activités suggérées selon la météo (EF-08). */
@Component({
  selector: 'app-suggestions',
  imports: [MatIconModule],
  templateUrl: './suggestions.html',
  styleUrl: './suggestions.scss',
})
export class Suggestions {
  readonly raison = input.required<string>();
  readonly suggestions = input.required<SuggestionDto[]>();
}
