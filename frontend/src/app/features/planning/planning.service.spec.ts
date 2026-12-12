import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { CriteresVoyageRequest } from './planning.models';
import { PlanningService, urlPartage } from './planning.service';

const CRITERES: CriteresVoyageRequest = {
  destinationPrincipaleId: 1,
  etapeIds: [],
  dureeJours: 3,
  devise: 'MAD',
  standing: 'STANDARD',
  compagnons: 'SOLO',
  thematiques: ['DESERT_SAHARA'],
  budgetGlobal: 3000,
};

describe('PlanningService', () => {
  let service: PlanningService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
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

  it('sauvegarde un voyage en envoyant les critères (EF-18)', () => {
    service.sauvegarder(CRITERES).subscribe();
    const req = http.expectOne('/api/voyages');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(CRITERES);
    req.flush({});
  });

  it('liste, consulte, partage et supprime mes voyages (EF-19)', () => {
    service.mesVoyages(1).subscribe();
    expect(http.expectOne('/api/voyages?page=1').request.method).toBe('GET');

    service.consulter(7).subscribe();
    expect(http.expectOne('/api/voyages/7').request.method).toBe('GET');

    service.partager(7).subscribe();
    expect(http.expectOne('/api/voyages/7/partage').request.method).toBe('POST');

    service.supprimer(7).subscribe();
    expect(http.expectOne('/api/voyages/7').request.method).toBe('DELETE');

    http.match(() => true).forEach((r) => r.flush({}));
  });

  it('ouvre un voyage partagé par son lien public', () => {
    service.consulterPartage('abc-123').subscribe();
    http.expectOne('/api/voyages/partages/abc-123').flush({});
  });

  it("construit l'adresse publique de partage", () => {
    expect(urlPartage('abc', 'https://mrhba.ma')).toBe('https://mrhba.ma/voyages/partages/abc');
  });
});
