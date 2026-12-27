import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap, provideRouter } from '@angular/router';
import { jetonFactice, profilFactice } from '../../../core/auth/jeton-test';
import { memoriserBrouillon } from '../brouillon-voyage';
import { CriteresVoyageRequest, VoyageGenereDto } from '../planning.models';
import { Planifier } from './planifier';

const CRITERES: CriteresVoyageRequest = {
  destinationPrincipaleId: 1,
  etapeIds: [2],
  dureeJours: 4,
  devise: 'EUR',
  standing: 'STANDARD',
  compagnons: 'COUPLE',
  thematiques: ['HISTOIRE_PATRIMOINE'],
  budgetGlobal: 1200,
};

const VOYAGE = {
  titre: 'Séjour à Marrakech',
  dureeJours: 4,
  devise: 'EUR',
  standing: 'STANDARD',
  compagnons: 'COUPLE',
  thematiques: ['HISTOIRE_PATRIMOINE'],
  destinationPrincipale: { id: 1, nom: 'Marrakech', region: null, latitude: 31.6295, longitude: -7.9811 },
  etapes: [],
  budget: { devise: 'EUR', budgetGlobal: 1200, budgetJournalier: 300, repartition: [] },
  jours: [],
  plats: [],
} as unknown as VoyageGenereDto;

/** Sauvegarde d'un voyage généré (EF-18) : connexion requise, sans perdre le voyage. */
describe('Planifier : sauvegarde', () => {
  let http: HttpTestingController;
  let router: Router;

  function creer(connecte: boolean, queryParams: Record<string, string> = {}) {
    localStorage.clear();
    if (connecte) {
      localStorage.setItem('auth.jeton', jetonFactice());
      localStorage.setItem('auth.profil', JSON.stringify(profilFactice()));
    }
    TestBed.configureTestingModule({
      imports: [Planifier],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { queryParamMap: convertToParamMap(queryParams) } },
        },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
    vi.spyOn(router, 'navigate').mockResolvedValue(true);
    const fixture = TestBed.createComponent(Planifier);
    fixture.detectChanges();
    http.expectOne('/api/villes').flush([]);
    return fixture;
  }

  const bouton = (el: HTMLElement) =>
    [...el.querySelectorAll('button')].find((b) =>
      b.textContent?.includes('Sauvegarder ce voyage'),
    );

  beforeEach(() => sessionStorage.clear());
  afterEach(() => http.verify());

  it('floute le programme d’un visiteur et l’invite à créer un compte ou se connecter', () => {
    memoriserBrouillon({ criteres: CRITERES, voyage: VOYAGE });
    const fixture = creer(false);
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    const action = (libelle: string) =>
      [...el.querySelectorAll<HTMLButtonElement>('.invitation button')].find((b) =>
        b.textContent?.includes(libelle),
      )!;

    const flou = el.querySelector('.flou')!;
    expect(flou.hasAttribute('inert')).toBe(true);
    expect(flou.getAttribute('aria-hidden')).toBe('true');
    expect(flou.querySelector('app-resultat')).not.toBeNull();
    expect(bouton(el)).toBeUndefined();

    action('Créer un compte').click();
    expect(router.navigate).toHaveBeenCalledWith(['/inscription'], {
      queryParams: { retour: '/planifier' },
    });
    action('Se connecter').click();
    expect(router.navigate).toHaveBeenCalledWith(['/connexion'], {
      queryParams: { retour: '/planifier' },
    });
    expect(JSON.parse(sessionStorage.getItem('planning.brouillon')!).criteres).toEqual(CRITERES);
    http.expectNone('/api/voyages');

    action('Modifier mes critères').click();
    fixture.detectChanges();
    expect(el.querySelector('.apercu')).toBeNull();
    expect(sessionStorage.getItem('planning.brouillon')).toBeNull();
  });

  it('au retour de la connexion, réaffiche le voyage et le sauvegarde avec ses critères', () => {
    memoriserBrouillon({ criteres: CRITERES, voyage: VOYAGE });
    const fixture = creer(true, { sauvegarder: '1' });

    const req = http.expectOne('/api/voyages');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(CRITERES);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Séjour à Marrakech');

    const sauve = {
      id: 42,
      dateCreation: '',
      estPartage: false,
      lienPartage: null,
      programme: VOYAGE,
    };
    req.flush(sauve);

    // La version renvoyée par l'API est transmise au détail.
    expect(router.navigate).toHaveBeenCalledWith(['/planifier/mes-voyages', 42], {
      state: { voyage: sauve, nouveau: true },
    });
    expect(sessionStorage.getItem('planning.brouillon')).toBeNull();
  });

  it('reprend le voyage sans sauvegarder si la page est rouverte sans demande de sauvegarde', () => {
    memoriserBrouillon({ criteres: CRITERES, voyage: VOYAGE });
    const fixture = creer(true);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Séjour à Marrakech');
    expect(fixture.nativeElement.querySelector('.flou')).toBeNull();
    expect(bouton(fixture.nativeElement)).toBeDefined();
    http.expectNone('/api/voyages');
  });
});
