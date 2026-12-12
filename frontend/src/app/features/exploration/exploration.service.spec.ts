import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { formaterDistance, formaterRayon, natureLieu } from './exploration.models';
import { ExplorationService } from './exploration.service';

describe('ExplorationService', () => {
  let service: ExplorationService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ExplorationService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('cherche les lieux autour de la position GPS avec rayon et catégorie', () => {
    service.lieuxAProximite({ latitude: 31.63, longitude: -7.99 }, 5000, 'MUSEE').subscribe();
    const req = http.expectOne((r) => r.url === '/api/lieux/proximite');
    expect(req.request.params.get('latitude')).toBe('31.63');
    expect(req.request.params.get('longitude')).toBe('-7.99');
    expect(req.request.params.get('rayon')).toBe('5000');
    expect(req.request.params.get('categorie')).toBe('MUSEE');
    expect(req.request.params.has('villeId')).toBe(false);
    req.flush({ content: [], page: { size: 50, number: 0, totalElements: 0, totalPages: 0 } });
  });

  it('cherche autour du centre d une ville, sans filtre', () => {
    service.lieuxAProximite({ villeId: 2 }, 2000, null).subscribe();
    const req = http.expectOne((r) => r.url === '/api/lieux/proximite');
    expect(req.request.params.get('villeId')).toBe('2');
    expect(req.request.params.has('latitude')).toBe(false);
    expect(req.request.params.has('categorie')).toBe(false);
    req.flush({ content: [], page: { size: 50, number: 0, totalElements: 0, totalPages: 0 } });
  });

  it('n envoie que les filtres d activités renseignés', () => {
    service.activites({ villeId: null, type: 'LOISIR', prixMax: 0, recherche: '  surf ' }, 1).subscribe();
    const req = http.expectOne((r) => r.url === '/api/activites');
    expect(req.request.params.has('villeId')).toBe(false);
    expect(req.request.params.get('type')).toBe('LOISIR');
    expect(req.request.params.get('prixMax')).toBe('0');
    expect(req.request.params.get('recherche')).toBe('surf');
    expect(req.request.params.get('page')).toBe('1');
    req.flush({ content: [], page: { size: 20, number: 1, totalElements: 0, totalPages: 0 } });
  });

  it('charge le détail d une activité', () => {
    service.activite(3).subscribe();
    http.expectOne('/api/activites/3').flush({});
  });

  it('ajoute (PUT) et retire (DELETE) un favori', () => {
    service.ajouterFavori(7).subscribe();
    expect(http.expectOne('/api/favoris/7').request.method).toBe('PUT');
    service.retirerFavori(7).subscribe();
    expect(http.expectOne('/api/favoris/7').request.method).toBe('DELETE');
  });
});

describe('formats de l exploration', () => {
  it('formate distances et rayons', () => {
    expect(formaterDistance(843)).toBe('840 m');
    expect(formaterDistance(1234)).toBe('1,2 km');
    expect(formaterDistance(12_600)).toBe('13 km');
    expect(formaterRayon(500)).toBe('500 m');
    expect(formaterRayon(5000)).toBe('5 km');
  });

  it('nomme un monument et une catégorie', () => {
    expect(natureLieu({ monument: true, categorie: null }).libelle).toBe('Monument');
    expect(natureLieu({ monument: false, categorie: 'CAFE' }).libelle).toBe('Café');
    expect(natureLieu({ monument: false, categorie: null }).libelle).toBe('Lieu');
  });
});
