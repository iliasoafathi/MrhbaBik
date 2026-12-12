import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { FavoriDto } from './exploration.models';
import { FavorisStore } from './favoris.store';

const FAVORI: FavoriDto = {
  lieuId: 7,
  nom: 'Jardin Majorelle',
  categorie: 'JARDIN',
  monument: false,
  adresse: null,
  latitude: 31.64,
  longitude: -8.0,
  horaires: 'Mo-Su 08:00-18:00',
  statutOuverture: 'OUVERT',
  ville: 'Marrakech',
  dateAjout: '2026-12-12T12:00:00',
};

describe('FavorisStore', () => {
  let store: FavorisStore;
  let http: HttpTestingController;
  let connecte: boolean;
  let router: Router;

  beforeEach(() => {
    connecte = true;
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          provide: AuthService,
          useValue: {
            estConnecte: () => connecte,
            estAdmin: () => false,
            utilisateur: () => (connecte ? { email: 'claire@exemple.ma' } : null),
          },
        },
      ],
    });
    store = TestBed.inject(FavorisStore);
    http = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
  });

  afterEach(() => http.verify());

  it('ajoute puis retire un lieu des favoris', () => {
    store.basculer(7)!.subscribe();
    http.expectOne('/api/favoris/7').flush(FAVORI);
    expect(store.estFavori(7)).toBe(true);

    store.basculer(7)!.subscribe();
    const req = http.expectOne('/api/favoris/7');
    expect(req.request.method).toBe('DELETE');
    req.flush(null);
    expect(store.estFavori(7)).toBe(false);
  });

  it('charge les favoris une seule fois par voyageur', () => {
    store.chargerSiBesoin();
    http.expectOne('/api/favoris').flush([FAVORI]);
    store.chargerSiBesoin();
    http.expectNone('/api/favoris');
    expect(store.favoris()).toHaveLength(1);
  });

  it('envoie un visiteur vers la connexion sans appeler l API', () => {
    connecte = false;
    const navigation = vi.spyOn(router, 'navigate').mockResolvedValue(true);

    expect(store.basculer(7)).toBeNull();

    expect(navigation).toHaveBeenCalledWith(['/connexion'], { queryParams: { retour: '/' } });
    http.expectNone('/api/favoris/7');
  });
});
