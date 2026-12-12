import { Component, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { ActivatedRoute, RouterLink } from '@angular/router';

/** Données de route attendues par l'écran « Bientôt disponible ». */
export interface DonneesBientot {
  titre: string;
  icone: string;
  description: string;
}

/** Écran temporaire des modules pas encore développés (Planifier, Explorer, Scanner). */
@Component({
  selector: 'app-bientot',
  imports: [RouterLink, MatButtonModule, MatIconModule],
  templateUrl: './bientot.html',
  styleUrl: './bientot.scss',
})
export class Bientot {
  protected readonly donnees = inject(ActivatedRoute).snapshot.data as DonneesBientot;
}
