import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AvisService } from './avis.service';

describe('AvisService', () => {
  let service: AvisService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(AvisService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('filtre les avis par sentiment et par page', () => {
    service.avis(7, 'NEGATIF', 2).subscribe();
    http.expectOne('/api/lieux/7/avis?page=2&sentiment=NEGATIF').flush(null);
    service.avis(7, null).subscribe();
    http.expectOne('/api/lieux/7/avis?page=0').flush(null);
  });

  it('publie, modifie et supprime', () => {
    const requete = { note: 5, texte: 'Un jardin magnifique' };
    service.publier(7, requete).subscribe();
    const publication = http.expectOne('/api/lieux/7/avis');
    expect(publication.request.method).toBe('POST');
    expect(publication.request.body).toEqual(requete);
    publication.flush(null);

    service.modifier(9, requete).subscribe();
    const modification = http.expectOne('/api/avis/9');
    expect(modification.request.method).toBe('PUT');
    modification.flush(null);

    service.supprimer(9).subscribe();
    const suppression = http.expectOne('/api/avis/9');
    expect(suppression.request.method).toBe('DELETE');
    suppression.flush(null);
  });
});
