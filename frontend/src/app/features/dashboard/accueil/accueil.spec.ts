import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { PositionService } from '../../../core/position/position.service';
import { MeteoDto, TableauDeBordDto } from '../dashboard.models';
import { Accueil } from './accueil';

const meteoIndisponible: MeteoDto = {
  disponible: false,
  temperature: null,
  codeMeteo: null,
  libelle: null,
  icone: null,
  vent: null,
  estJour: null,
  source: 'Open-Meteo (CC BY 4.0)',
  sourceUrl: 'https://open-meteo.com/',
};

const tableau: TableauDeBordDto = {
  ville: { id: 1, nom: 'Marrakech', region: 'Marrakech-Safi', latitude: 31.6295, longitude: -7.9811 },
  distanceKm: null,
  positionParDefaut: true,
  meteo: meteoIndisponible,
  raisonSuggestions: 'Nos incontournables, quel que soit le temps.',
  suggestions: [],
};

describe('Accueil', () => {
  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      imports: [Accueil],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: PositionService, useValue: { obtenir: () => Promise.resolve({ etat: 'refusee' }) } },
      ],
    });
  });

  it('sans position, affiche la ville par défaut, la météo indisponible et l’attribution', async () => {
    const fixture = TestBed.createComponent(Accueil);
    const http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
    await fixture.whenStable();

    const req = http.expectOne('/api/tableau-de-bord');
    expect(req.request.params.keys()).toEqual([]);
    req.flush(tableau);
    http.expectOne('/api/services-voyageurs').flush([]);
    http.expectOne('/api/numeros-urgence').flush([{ id: 1, service: 'Police', numero: '19', ville: null }]);
    http.expectOne('/api/evenements?page=0&taille=6').flush({
      content: [],
      page: { size: 6, number: 0, totalElements: 0, totalPages: 0 },
    });
    fixture.detectChanges();
    await fixture.whenStable();

    const element = fixture.nativeElement as HTMLElement;
    expect(element.textContent).toContain('Marrakech (ville par défaut)');
    expect(element.textContent).toContain('Localisation refusée');
    expect(element.textContent).toContain('Météo momentanément indisponible');
    expect(element.querySelector('a[href="https://open-meteo.com/"]')).not.toBeNull();
    expect(element.querySelector('a[href="tel:19"]')).not.toBeNull();
  });
});
