import {
  Component,
  ElementRef,
  OnDestroy,
  ViewEncapsulation,
  afterNextRender,
  effect,
  input,
  viewChild,
} from '@angular/core';
import * as L from 'leaflet';

export interface PointCarte {
  id: number;
  latitude: number;
  longitude: number;
  titre: string;
  detail?: string;
  favori?: boolean;
}

/** Vue d'ensemble du Maroc quand il n'y a ni position ni point. */
const MAROC: L.LatLngTuple = [31.8, -7.1];

/**
 * Carte Leaflet avec tuiles OpenStreetMap (seul appel externe autorisé depuis le navigateur).
 * L'attribution « © OpenStreetMap contributors » reste toujours visible.
 * Marqueurs vectoriels (cercles) : aucune image à charger, couleurs portées par les classes CSS.
 */
@Component({
  selector: 'app-carte',
  template: `<div #conteneur class="carte-leaflet" role="region" [attr.aria-label]="libelle()"></div>`,
  styleUrl: './carte.scss',
  // Les éléments créés par Leaflet sont hors de la vue Angular : styles non encapsulés, préfixés.
  encapsulation: ViewEncapsulation.None,
})
export class Carte implements OnDestroy {
  readonly points = input<PointCarte[]>([]);
  /** Position de l'utilisateur (ou centre de la ville choisie). */
  readonly position = input<{ latitude: number; longitude: number } | null>(null);
  readonly libelle = input('Carte des lieux');

  private readonly conteneur = viewChild.required<ElementRef<HTMLDivElement>>('conteneur');
  private carte: L.Map | null = null;
  private readonly calque = L.layerGroup();

  constructor() {
    afterNextRender(() => {
      this.carte = L.map(this.conteneur().nativeElement, { zoomControl: true }).setView(MAROC, 5);
      L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
        maxZoom: 19,
        attribution:
          '© <a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noopener">OpenStreetMap</a> contributors',
      }).addTo(this.carte);
      this.calque.addTo(this.carte);
      this.dessiner();
    });
    effect(() => {
      this.points();
      this.position();
      this.dessiner();
    });
  }

  ngOnDestroy(): void {
    this.carte?.remove();
  }

  private dessiner(): void {
    if (!this.carte) {
      return;
    }
    this.calque.clearLayers();
    const limites: L.LatLngTuple[] = [];
    const position = this.position();
    if (position) {
      const p: L.LatLngTuple = [position.latitude, position.longitude];
      L.circleMarker(p, { radius: 8, className: 'marqueur-position' })
        .bindTooltip('Vous êtes ici')
        .addTo(this.calque);
      limites.push(p);
    }
    for (const point of this.points()) {
      const p: L.LatLngTuple = [point.latitude, point.longitude];
      L.circleMarker(p, {
        radius: point.favori ? 10 : 8,
        className: point.favori ? 'marqueur-lieu marqueur-favori' : 'marqueur-lieu',
      })
        .bindPopup(contenuPopup(point))
        .addTo(this.calque);
      limites.push(p);
    }
    if (limites.length > 1) {
      this.carte.fitBounds(L.latLngBounds(limites), { padding: [32, 32], maxZoom: 16 });
    } else if (limites.length === 1) {
      this.carte.setView(limites[0], 15);
    } else {
      this.carte.setView(MAROC, 5);
    }
  }
}

/** Popup construite en DOM (textContent) : aucun HTML injecté depuis les données. */
function contenuPopup(point: PointCarte): HTMLElement {
  const div = document.createElement('div');
  div.className = 'popup-lieu';
  const titre = document.createElement('strong');
  titre.textContent = (point.favori ? '♥ ' : '') + point.titre;
  div.append(titre);
  if (point.detail) {
    const detail = document.createElement('span');
    detail.textContent = point.detail;
    div.append(detail);
  }
  return div;
}
