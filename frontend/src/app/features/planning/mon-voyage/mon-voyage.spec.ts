import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { MatDialog } from '@angular/material/dialog';
import { ActivatedRoute, Router, convertToParamMap, provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { jetonFactice, profilFactice } from '../../../core/auth/jeton-test';
import { VoyageGenereDto, VoyageSauvegardeDto } from '../planning.models';
import { MonVoyage } from './mon-voyage';

const VOYAGE: VoyageSauvegardeDto = {
  id: 7,
  dateCreation: '2026-12-01T10:00:00',
  estPartage: false,
  lienPartage: null,
  programme: {
    titre: 'Séjour à Fès',
    thematiques: [],
    etapes: [],
    jours: [],
    plats: [],
    budget: { devise: 'MAD', budgetGlobal: 3000, budgetJournalier: 1000, repartition: [] },
  } as unknown as VoyageGenereDto,
};

/** Détail d'un voyage sauvegardé (EF-19) : partage et suppression avec confirmation. */
describe('MonVoyage', () => {
  let http: HttpTestingController;
  let router: Router;
  let confirmer: boolean;

  beforeEach(() => {
    localStorage.setItem('auth.jeton', jetonFactice());
    localStorage.setItem('auth.profil', JSON.stringify(profilFactice()));
    history.replaceState({}, '');
    confirmer = false;
    TestBed.configureTestingModule({
      imports: [MonVoyage],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap({ id: '7' }) } },
        },
        {
          provide: MatDialog,
          useValue: { open: vi.fn(() => ({ afterClosed: () => of(confirmer) })) },
        },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
    vi.spyOn(router, 'navigate').mockResolvedValue(true);
  });

  afterEach(() => http.verify());

  function creer() {
    const fixture = TestBed.createComponent(MonVoyage);
    fixture.detectChanges();
    http.expectOne('/api/voyages/7').flush(VOYAGE);
    fixture.detectChanges();
    return fixture;
  }

  const bouton = (el: HTMLElement, texte: string) =>
    [...el.querySelectorAll('button')].find((b) => b.textContent?.includes(texte))!;

  it('charge tout le programme en un seul appel', () => {
    const fixture = creer();
    expect(fixture.nativeElement.textContent).toContain('Séjour à Fès');
  });

  it("ne supprime rien si l'utilisateur annule la confirmation", () => {
    const fixture = creer();
    bouton(fixture.nativeElement, 'Supprimer').click();

    expect(TestBed.inject(MatDialog).open).toHaveBeenCalled();
    http.expectNone({ method: 'DELETE' });
  });

  it('supprime après confirmation puis revient à la liste', () => {
    const fixture = creer();
    confirmer = true;
    bouton(fixture.nativeElement, 'Supprimer').click();

    const req = http.expectOne('/api/voyages/7');
    expect(req.request.method).toBe('DELETE');
    req.flush(null);
    expect(router.navigate).toHaveBeenCalledWith(['/planifier/mes-voyages']);
  });

  it('partage le voyage et affiche le lien public', () => {
    const fixture = creer();
    bouton(fixture.nativeElement, 'Partager').click();

    http.expectOne('/api/voyages/7/partage').flush({ lienPartage: 'abc' });
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('/voyages/partages/abc');
  });
});
