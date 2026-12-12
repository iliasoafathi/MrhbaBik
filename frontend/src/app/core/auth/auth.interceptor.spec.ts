import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { authInterceptor } from './auth.interceptor';
import { AuthService } from './auth.service';
import { jetonFactice, profilFactice } from './jeton-test';

describe('authInterceptor', () => {
  let http: HttpClient;
  let controleur: HttpTestingController;
  let auth: AuthService;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpClient);
    controleur = TestBed.inject(HttpTestingController);
    auth = TestBed.inject(AuthService);
  });

  afterEach(() => controleur.verify());

  function connecter(): string {
    const jeton = jetonFactice();
    localStorage.setItem('auth.jeton', jeton);
    localStorage.setItem('auth.profil', JSON.stringify(profilFactice()));
    // Recharge la session depuis le stockage.
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpClient);
    controleur = TestBed.inject(HttpTestingController);
    auth = TestBed.inject(AuthService);
    return jeton;
  }

  it("n'ajoute pas d'en-tête sans session", () => {
    http.get('/api/profil').subscribe({ error: () => undefined });
    const req = controleur.expectOne('/api/profil');
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush(null);
  });

  it('ajoute le jeton aux appels /api', () => {
    const jeton = connecter();
    http.get('/api/profil').subscribe();
    const req = controleur.expectOne('/api/profil');
    expect(req.request.headers.get('Authorization')).toBe(`Bearer ${jeton}`);
    req.flush(profilFactice());
  });

  it("n'envoie pas le jeton hors /api", () => {
    connecter();
    http.get('https://tile.openstreetmap.org/1/1/1.png').subscribe();
    const req = controleur.expectOne('https://tile.openstreetmap.org/1/1/1.png');
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush(null);
  });

  it("sur 401 sans jeton (visiteur), ne redirige pas", () => {
    const navigation = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);

    http.get('/api/lieux').subscribe({ error: () => undefined });
    controleur.expectOne('/api/lieux').flush(null, { status: 401, statusText: 'Unauthorized' });

    expect(navigation).not.toHaveBeenCalled();
  });

  it('sur 401, ferme la session et renvoie vers la connexion', () => {
    connecter();
    const navigation = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);

    http.get('/api/profil').subscribe({ error: () => undefined });
    controleur.expectOne('/api/profil').flush(null, { status: 401, statusText: 'Unauthorized' });

    expect(auth.estConnecte()).toBe(false);
    expect(navigation).toHaveBeenCalledWith(['/connexion'], expect.anything());
  });
});
