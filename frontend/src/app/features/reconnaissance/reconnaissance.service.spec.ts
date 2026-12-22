import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { dimensionsReduites } from './photo';
import { ReconnaissanceService } from './reconnaissance.service';

describe('ReconnaissanceService', () => {
  let service: ReconnaissanceService;
  let http: HttpTestingController;
  const photo = new Blob(['x'], { type: 'image/jpeg' });

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ReconnaissanceService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('envoie la photo et la position', () => {
    service.reconnaitre(photo, { latitude: 34.02, longitude: -6.82 }).subscribe();
    const corps = http.expectOne('/api/reconnaissances').request.body as FormData;
    expect((corps.get('image') as File).type).toBe('image/jpeg');
    expect(corps.get('latitude')).toBe('34.02');
    expect(corps.get('longitude')).toBe('-6.82');
    expect(corps.has('villeId')).toBe(false);
  });

  it('envoie la ville à défaut de position', () => {
    service.reconnaitre(photo, { villeId: 5 }).subscribe();
    const corps = http.expectOne('/api/reconnaissances').request.body as FormData;
    expect(corps.get('villeId')).toBe('5');
    expect(corps.has('latitude')).toBe(false);
  });

  it("demande les monuments d'une ville et une fiche", () => {
    service.monumentsDeLaVille(1).subscribe();
    service.ficheMonument(10).subscribe();
    http.expectOne('/api/monuments?villeId=1');
    http.expectOne('/api/monuments/10');
  });
});

describe('dimensionsReduites', () => {
  it('ramène le plus grand côté à 1024 px en gardant les proportions', () => {
    expect(dimensionsReduites(4000, 3000)).toEqual({ largeur: 1024, hauteur: 768 });
    expect(dimensionsReduites(3000, 4000)).toEqual({ largeur: 768, hauteur: 1024 });
  });

  it("n'agrandit pas une petite photo et garde au moins 1 px", () => {
    expect(dimensionsReduites(640, 480)).toEqual({ largeur: 640, hauteur: 480 });
    expect(dimensionsReduites(10000, 1)).toEqual({ largeur: 1024, hauteur: 1 });
  });
});
