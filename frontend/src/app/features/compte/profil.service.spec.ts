import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AuthService } from '../../core/auth/auth.service';
import { profilFactice } from '../../core/auth/jeton-test';
import { ProfilService } from './profil.service';

describe('ProfilService', () => {
  let service: ProfilService;
  let http: HttpTestingController;
  let auth: AuthService;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(ProfilService);
    http = TestBed.inject(HttpTestingController);
    auth = TestBed.inject(AuthService);
  });

  afterEach(() => http.verify());

  it('consulter : GET /api/profil et met à jour le profil en session', () => {
    let recu: unknown;
    service.consulter().subscribe((p) => (recu = p));

    const req = http.expectOne('/api/profil');
    expect(req.request.method).toBe('GET');
    req.flush(profilFactice());

    expect(recu).toEqual(profilFactice());
    expect(auth.utilisateur()?.nom).toBe('Martin');
  });

  it('modifier : PUT /api/profil avec les nouvelles valeurs', () => {
    const modification = { nom: 'Dupont', prenom: 'Claire', langue: 'en', devisePreferee: 'USD' as const };
    service.modifier(modification).subscribe();

    const req = http.expectOne('/api/profil');
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual(modification);
    req.flush(profilFactice({ nom: 'Dupont', langue: 'en', devisePreferee: 'USD' }));

    expect(auth.utilisateur()?.nom).toBe('Dupont');
  });

  it('modifier : propage une erreur de validation', () => {
    let statut = 0;
    service
      .modifier({ nom: '', prenom: 'Claire', langue: null, devisePreferee: null })
      .subscribe({ error: (e) => (statut = e.status) });

    http.expectOne('/api/profil').flush({ code: 'VALIDATION', message: 'nom : obligatoire' }, { status: 400, statusText: 'Bad Request' });

    expect(statut).toBe(400);
  });
});
