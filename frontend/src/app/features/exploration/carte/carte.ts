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

export interface Coordonnees {
  latitude: number;
  longitude: number;
}

/** Vue d'ensemble du Maroc quand il n'y a ni position, ni ville, ni point. */
const MAROC: L.LatLngTuple = [31.8, -7.1];

/**
 * Marqueurs en HTML (divIcon) aux couleurs de la charte : aucune image à charger, ce qui évite le
 * problème des icônes par défaut de Leaflet (chemins d'images cassés une fois le CSS empaqueté).
 * Lieu : épingle sable ; favori : épingle sable foncé ; ma position : point sarcelle.
 */
const ICONE_LIEU = L.divIcon({
  className: 'marqueur marqueur-lieu',
  html: '<span class="epingle"></span>',
  iconSize: [24, 24],
  iconAnchor: [12, 28],
  popupAnchor: [0, -28],
});
const ICONE_FAVORI = L.divIcon({
  className: 'marqueur marqueur-favori',
  html: '<span class="epingle"></span>',
  iconSize: [24, 24],
  iconAnchor: [12, 28],
  popupAnchor: [0, -28],
});
const ICONE_POSITION = L.divIcon({
  className: 'marqueur marqueur-position',
  html: '<span class="point"></span>',
  iconSize: [20, 20],
  iconAnchor: [10, 10],
});

/**
 * Carte Leaflet avec tuiles OpenStreetMap (seul appel externe autorisé depuis le navigateur).
 * L'attribution « © OpenStreetMap contributors » reste toujours visible.
 *
 * La taille du conteneur est surveillée (ResizeObserver) : Leaflet mesure son conteneur une seule fois,
 * une carte créée avant sa mise en page définitive affiche des tuiles éparpillées et un centre décalé.
 * À chaque changement de taille : invalidateSize() puis recadrage (marqueurs, position, ville, rayon).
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
  /** Position GPS de l'utilisateur (point sarcelle « Vous êtes ici »). */
  readonly position = input<Coordonnees | null>(null);
  /** Centre de la recherche quand il n'y a pas de position GPS (ex. centre de la ville choisie). */
  readonly centre = input<Coordonnees | null>(null);
  /** Rayon de recherche en mètres, tracé autour de la position ou du centre. */
  readonly rayon = input<number | null>(null);
  readonly libelle = input('Carte des lieux');

  private readonly conteneur = viewChild.required<ElementRef<HTMLDivElement>>('conteneur');
  private carte: L.Map | null = null;
  private observateur: ResizeObserver | null = null;
  private readonly calque = L.layerGroup();
  private derniereTaille = '';

  constructor() {
    afterNextRender(() => {
      const element = this.conteneur().nativeElement;
      this.carte = L.map(element, { zoomControl: true }).setView(MAROC, 5);
      L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
        maxZoom: 19,
        attribution:
          '© <a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noopener">OpenStreetMap</a> contributors',
      }).addTo(this.carte);
      this.calque.addTo(this.carte);
      this.dessiner();
      this.observateur = new ResizeObserver(() => this.redimensionner());
      this.observateur.observe(element);
    });
    effect(() => {
      // Dépendances : tout changement de données redessine et recadre la carte.
      this.points();
      this.position();
      this.centre();
      this.rayon();
      this.dessiner();
    });
  }

  ngOnDestroy(): void {
    this.observateur?.disconnect();
    this.carte?.remove();
  }

  /** Conteneur affiché, masqué ou redimensionné : Leaflet doit remesurer, puis on recadre. */
  private redimensionner(): void {
    const element = this.conteneur().nativeElement;
    const taille = `${element.clientWidth}x${element.clientHeight}`;
    if (!this.carte || element.clientWidth === 0 || element.clientHeight === 0 || taille === this.derniereTaille) {
      return;
    }
    this.derniereTaille = taille;
    this.carte.invalidateSize({ pan: false });
    this.recadrer();
  }

  private dessiner(): void {
    if (!this.carte) {
      return;
    }
    this.calque.clearLayers();
    const reference = this.position() ?? this.centre();
    const rayon = this.rayon();
    if (reference && rayon) {
      L.circle([reference.latitude, reference.longitude], {
        radius: rayon,
        className: 'cercle-rayon',
        interactive: false,
      }).addTo(this.calque);
    }
    for (const point of this.points()) {
      L.marker([point.latitude, point.longitude], {
        icon: point.favori ? ICONE_FAVORI : ICONE_LIEU,
        title: point.titre,
        alt: point.titre,
        riseOnHover: true,
      })
        .bindPopup(contenuPopup(point))
        .addTo(this.calque);
    }
    const position = this.position();
    if (position) {
      L.marker([position.latitude, position.longitude], {
        icon: ICONE_POSITION,
        title: 'Vous êtes ici',
        alt: 'Vous êtes ici',
        zIndexOffset: 1000,
        keyboard: false,
      })
        .bindTooltip('Vous êtes ici')
        .addTo(this.calque);
    }
    this.recadrer();
  }

  /** Zoom ajusté aux marqueurs (et à la position) ; sinon au rayon autour du centre ; sinon le Maroc. */
  private recadrer(): void {
    if (!this.carte) {
      return;
    }
    const reference = this.position() ?? this.centre();
    const limites: L.LatLngTuple[] = this.points().map((p) => [p.latitude, p.longitude]);
    if (limites.length > 0 && this.position()) {
      limites.push([this.position()!.latitude, this.position()!.longitude]);
    }
    const rayon = this.rayon();
    if (limites.length > 1) {
      this.carte.fitBounds(L.latLngBounds(limites), { padding: [32, 32], maxZoom: 16 });
    } else if (limites.length === 1) {
      this.carte.setView(limites[0], 15);
    } else if (reference && rayon) {
      this.carte.fitBounds(L.latLng(reference.latitude, reference.longitude).toBounds(rayon * 2), {
        padding: [16, 16],
      });
    } else if (reference) {
      this.carte.setView([reference.latitude, reference.longitude], 14);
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
