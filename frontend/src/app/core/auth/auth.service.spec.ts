import { HttpErrorResponse, provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AuthService, estExpire, messageErreur } from './auth.service';
import { jetonFactice, profilFactice, reponseFactice } from './jeton-test';

describe('AuthService', () => {
  let http: HttpTestingController;

  function creer(): AuthService {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    http = TestBed.inject(HttpTestingController);
    return TestBed.inject(AuthService);
  }

  beforeEach(() => localStorage.clear());
  afterEach(() => http.verify());

  it('connexion : envoie les identifiants et ouvre la session', () => {
    const auth = creer();
    const reponse = reponseFactice();

    auth.connexion({ email: 'claire@exemple.ma', motDePasse: 'secret123' }).subscribe();
    const req = http.expectOne('/api/auth/connexion');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ email: 'claire@exemple.ma', motDePasse: 'secret123' });
    req.flush(reponse);

    expect(auth.estConnecte()).toBe(true);
    expect(auth.estAdmin()).toBe(false);
    expect(auth.token).toBe(reponse.token);
    expect(auth.utilisateur()?.prenom).toBe('Claire');
    expect(localStorage.getItem('auth.jeton')).toBe(reponse.token);
  });

  it('inscription : ouvre la session du nouveau voyageur', () => {
    const auth = creer();

    auth
      .inscription({
        nom: 'Martin',
        prenom: 'Claire',
        email: 'claire@exemple.ma',
        motDePasse: 'secret123',
        langue: 'fr',
        devisePreferee: 'EUR',
      })
      .subscribe();
    http.expectOne({ method: 'POST', url: '/api/auth/inscription' }).flush(reponseFactice());

    expect(auth.estConnecte()).toBe(true);
  });

  it('connexion refusée : pas de session', () => {
    const auth = creer();
    let erreur: unknown;

    auth.connexion({ email: 'claire@exemple.ma', motDePasse: 'faux' }).subscribe({ error: (e) => (erreur = e) });
    http
      .expectOne('/api/auth/connexion')
      .flush({ code: 'IDENTIFIANTS_INVALIDES', message: 'Email ou mot de passe incorrect.' }, { status: 401, statusText: 'Unauthorized' });

    expect(auth.estConnecte()).toBe(false);
    expect(messageErreur(erreur)).toBe('Email ou mot de passe incorrect.');
  });

  it('administrateur : estAdmin vrai', () => {
    const auth = creer();
    auth.connexion({ email: 'admin@tourisme.ma', motDePasse: 'x' }).subscribe();
    http.expectOne('/api/auth/connexion').flush(reponseFactice({ role: 'ADMIN' }));

    expect(auth.estAdmin()).toBe(true);
  });

  it('déconnexion : vide la session et le stockage', () => {
    const auth = creer();
    auth.connexion({ email: 'claire@exemple.ma', motDePasse: 'x' }).subscribe();
    http.expectOne('/api/auth/connexion').flush(reponseFactice());

    auth.deconnexion();

    expect(auth.estConnecte()).toBe(false);
    expect(auth.utilisateur()).toBeNull();
    expect(localStorage.getItem('auth.jeton')).toBeNull();
  });

  it('restaure une session valide depuis le stockage', () => {
    const jeton = jetonFactice();
    localStorage.setItem('auth.jeton', jeton);
    localStorage.setItem('auth.profil', JSON.stringify(profilFactice()));

    const auth = creer();

    expect(auth.estConnecte()).toBe(true);
    expect(auth.token).toBe(jeton);
  });

  it('ignore un jeton expiré dans le stockage', () => {
    localStorage.setItem('auth.jeton', jetonFactice(-60));
    localStorage.setItem('auth.profil', JSON.stringify(profilFactice()));

    const auth = creer();

    expect(auth.estConnecte()).toBe(false);
    expect(localStorage.getItem('auth.jeton')).toBeNull();
  });
});

describe('estExpire', () => {
  it('distingue un jeton valide, expiré ou illisible', () => {
    expect(estExpire(jetonFactice(60))).toBe(false);
    expect(estExpire(jetonFactice(-60))).toBe(true);
    expect(estExpire('nimporte-quoi')).toBe(true);
  });
});

describe('messageErreur', () => {
  it('signale un serveur injoignable', () => {
    expect(messageErreur(new HttpErrorResponse({ status: 0 }))).toContain('injoignable');
  });

  it('utilise le message par défaut sans corps exploitable', () => {
    expect(messageErreur(new HttpErrorResponse({ status: 500 }), 'Défaut')).toBe('Défaut');
  });
});
