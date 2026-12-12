import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { CriteresVoyageRequest } from './planning.models';
import { PlanningService } from './planning.service';

describe('PlanningService', () => {
  let service: PlanningService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(PlanningService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('charge les villes', () => {
    service.villes().subscribe();
    http.expectOne('/api/villes').flush([]);
  });

  it('envoie les critères en POST pour générer un itinéraire', () => {
    const criteres: CriteresVoyageRequest = {
      destinationPrincipaleId: 1,
      etapeIds: [2],
      dureeJours: 5,
      devise: 'EUR',
      standing: 'STANDARD',
      compagnons: 'COUPLE',
      thematiques: ['HISTOIRE_PATRIMOINE'],
      budgetGlobal: 1500,
    };
    service.generer(criteres).subscribe();
    const req = http.expectOne('/api/voyages/generer');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(criteres);
    req.flush({});
  });
});
