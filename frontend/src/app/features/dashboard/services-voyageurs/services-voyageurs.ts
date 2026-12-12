import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { messageErreur } from '../../../core/auth/auth.service';
import { ServiceVoyageurDto, TypeService } from '../dashboard.models';
import { DashboardService } from '../dashboard.service';

export const TYPES_SERVICE: readonly { type: TypeService; libelle: string; icone: string }[] = [
  { type: 'TRANSPORT', libelle: 'Transport', icone: 'local_taxi' },
  { type: 'ESIM', libelle: 'eSIM', icone: 'sim_card' },
  { type: 'ASSURANCE', libelle: 'Assurance', icone: 'health_and_safety' },
  { type: 'LOCATION', libelle: 'Location', icone: 'directions_car' },
];

/** Services voyageurs (EF-09) : redirection vers le partenaire, aucun paiement dans l'application. */
@Component({
  selector: 'app-services-voyageurs',
  imports: [MatButtonModule, MatIconModule],
  templateUrl: './services-voyageurs.html',
  styleUrl: './services-voyageurs.scss',
})
export class ServicesVoyageurs implements OnInit {
  private readonly dashboard = inject(DashboardService);

  protected readonly types = TYPES_SERVICE;
  protected readonly services = signal<ServiceVoyageurDto[]>([]);
  protected readonly filtre = signal<TypeService | null>(null);
  protected readonly chargement = signal(true);
  protected readonly erreur = signal<string | null>(null);

  protected readonly servicesAffiches = computed(() => {
    const f = this.filtre();
    return f ? this.services().filter((s) => s.type === f) : this.services();
  });

  ngOnInit(): void {
    this.charger();
  }

  protected charger(): void {
    this.chargement.set(true);
    this.erreur.set(null);
    this.dashboard.servicesVoyageurs().subscribe({
      next: (s) => {
        this.services.set(s);
        this.chargement.set(false);
      },
      error: (e: unknown) => {
        this.erreur.set(messageErreur(e, 'Impossible de charger les services voyageurs.'));
        this.chargement.set(false);
      },
    });
  }

  protected icone(type: TypeService): string {
    return TYPES_SERVICE.find((t) => t.type === type)?.icone ?? 'travel';
  }
}
