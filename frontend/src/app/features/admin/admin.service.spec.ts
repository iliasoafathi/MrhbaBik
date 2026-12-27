import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AdminService } from './admin.service';

describe('AdminService', () => {
  let service: AdminService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(AdminService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('liste le contenu avec ses filtres', () => {
    service.lister('lieux', { recherche: ' café ', villeId: 2, page: 1 }).subscribe();
    http.expectOne('/api/admin/lieux?page=1&recherche=caf%C3%A9&villeId=2').flush(null);
    service.lister('plats').subscribe();
    http.expectOne('/api/admin/plats?page=0').flush(null);
  });

  it('crée, modifie et supprime un contenu', () => {
    const requete = { service: 'Police', numero: '19', villeId: null };
    service.creer('numeros-urgence', requete).subscribe();
    const creation = http.expectOne('/api/admin/numeros-urgence');
    expect(creation.request.method).toBe('POST');
    expect(creation.request.body).toEqual(requete);
    creation.flush(null);

    service.modifier('numeros-urgence', 4, requete).subscribe();
    const modification = http.expectOne('/api/admin/numeros-urgence/4');
    expect(modification.request.method).toBe('PUT');
    modification.flush(null);

    service.supprimer('numeros-urgence', 4).subscribe();
    const suppression = http.expectOne('/api/admin/numeros-urgence/4');
    expect(suppression.request.method).toBe('DELETE');
    suppression.flush(null);
  });

  it('consulte les avis et les statistiques', () => {
    service.avis('NEGATIF', 2).subscribe();
    http.expectOne('/api/admin/avis?page=2&sentiment=NEGATIF').flush(null);
    service.statistiques({ lieuId: 7, debut: '2026-12-01', fin: '2026-12-31' }).subscribe();
    http.expectOne('/api/admin/avis/statistiques?lieuId=7&debut=2026-12-01&fin=2026-12-31').flush(null);
    service.statistiques({ lieuId: null, debut: '', fin: '' }).subscribe();
    http.expectOne('/api/admin/avis/statistiques').flush(null);
  });
});
