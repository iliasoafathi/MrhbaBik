import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { DashboardService } from './dashboard.service';

describe('DashboardService', () => {
  let service: DashboardService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(DashboardService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('envoie la position au tableau de bord', () => {
    service.tableauDeBord({ latitude: 31.63, longitude: -7.98 }).subscribe();
    const req = http.expectOne((r) => r.url === '/api/tableau-de-bord');
    expect(req.request.params.get('lat')).toBe('31.63');
    expect(req.request.params.get('lon')).toBe('-7.98');
    req.flush({});
  });

  it("n'envoie aucune position par défaut", () => {
    service.tableauDeBord().subscribe();
    const req = http.expectOne('/api/tableau-de-bord');
    expect(req.request.params.keys()).toEqual([]);
    req.flush({});
  });

  it('demande les numéros de la ville ou les numéros nationaux', () => {
    service.numerosUrgence(3).subscribe();
    http.expectOne('/api/numeros-urgence?villeId=3').flush([]);
    service.numerosUrgence().subscribe();
    http.expectOne('/api/numeros-urgence').flush([]);
  });

  it('pagine les événements et charge un détail', () => {
    service.evenements(1, 6).subscribe();
    http.expectOne('/api/evenements?page=1&taille=6').flush({ content: [], page: {} });
    service.evenement(7).subscribe();
    http.expectOne('/api/evenements/7').flush({});
  });

  it('filtre les services voyageurs par type', () => {
    service.servicesVoyageurs('ESIM').subscribe();
    http.expectOne('/api/services-voyageurs?type=ESIM').flush([]);
  });
});
