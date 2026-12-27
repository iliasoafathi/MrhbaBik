import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Type } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MAT_DIALOG_DATA, MatDialog, MatDialogRef } from '@angular/material/dialog';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { AvisAdmin } from './avis/avis';
import { ContenuAdmin } from './contenu/contenu';
import { typeContenu } from './contenu.config';
import { DonneesFormulaire, FormulaireContenu } from './formulaire-contenu/formulaire-contenu';
import { StatistiquesAdmin } from './statistiques/statistiques';

const page = <T>(content: T[]) => ({
  content,
  page: { size: 20, number: 0, totalElements: content.length, totalPages: 1 },
});
const VILLE = { id: 1, nom: 'Marrakech', region: null, latitude: 31.6, longitude: -7.9 };
const PLAT = { id: 3, nom: 'Tanjia', description: null, imageUrl: null, villeId: 1, ville: 'Marrakech' };

describe('Administration', () => {
  let http: HttpTestingController;
  const fermer = vi.fn();

  async function monter<T>(composant: Type<T>, donnees?: DonneesFormulaire): Promise<ComponentFixture<T>> {
    TestBed.configureTestingModule({
      imports: [composant],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        { provide: ActivatedRoute, useValue: { paramMap: of(convertToParamMap({ ressource: 'plats' })) } },
        { provide: MAT_DIALOG_DATA, useValue: donnees },
        { provide: MatDialogRef, useValue: { close: fermer } },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(composant);
    fixture.detectChanges();
    return fixture;
  }

  async function rafraichir(fixture: ComponentFixture<unknown>): Promise<HTMLElement> {
    fixture.detectChanges();
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  afterEach(() => http.verify());

  it('affiche le contenu et le supprime après confirmation', async () => {
    const fixture = await monter(ContenuAdmin);
    http.expectOne('/api/villes').flush([VILLE]);
    http.expectOne('/api/admin/partenaires').flush([]);
    http.expectOne('/api/admin/plats?page=0').flush(page([PLAT]));
    const el = await rafraichir(fixture);
    expect(el.textContent).toContain('Tanjia');

    vi.spyOn(TestBed.inject(MatDialog), 'open').mockReturnValue({ afterClosed: () => of(true) } as never);
    el.querySelector<HTMLButtonElement>('[aria-label="Supprimer Tanjia"]')!.click();
    const suppression = http.expectOne('/api/admin/plats/3');
    expect(suppression.request.method).toBe('DELETE');
    suppression.flush(null);
    http.expectOne('/api/admin/plats?page=0').flush(page([]));
    expect((await rafraichir(fixture)).textContent).toContain('Aucun élément pour le moment.');
  });

  it('valide puis enregistre un formulaire', async () => {
    const fixture = await monter(FormulaireContenu, {
      type: typeContenu('plats')!,
      element: null,
      villes: [VILLE],
      partenaires: [],
    });
    const composant = fixture.componentInstance as any;
    composant.enregistrer();
    http.expectNone('/api/admin/plats');

    composant.formulaire.patchValue({ nom: ' Tanjia ', villeId: 1, description: '  ' });
    composant.enregistrer();
    const creation = http.expectOne('/api/admin/plats');
    expect(creation.request.body).toEqual({ nom: 'Tanjia', villeId: 1, description: null, imageUrl: null });
    creation.flush(PLAT);
    expect(fermer).toHaveBeenCalledWith(PLAT);
  });

  it('présente les avis en lecture seule', async () => {
    const fixture = await monter(AvisAdmin);
    http.expectOne('/api/admin/avis?page=0').flush(
      page([
        {
          id: 1,
          auteur: 'Claire M.',
          note: 5,
          texte: 'Superbe',
          date: '2026-12-26T11:00:00',
          sentiment: 'POSITIF',
          scoreSentiment: 0.9,
          lieuId: 4,
          lieu: 'Koutoubia',
          monument: true,
          ville: 'Marrakech',
        },
      ]),
    );
    const el = await rafraichir(fixture);
    expect(el.textContent).toContain('Koutoubia');
    expect(el.querySelector('li button')).toBeNull();
  });

  it('filtre les statistiques et refuse une période inversée', async () => {
    const contexte = vi.spyOn(HTMLCanvasElement.prototype, 'getContext').mockReturnValue(null);
    onTestFinished(() => contexte.mockRestore());
    const fixture = await monter(StatistiquesAdmin);
    http.expectOne('/api/admin/avis/lieux').flush([]);
    http
      .expectOne('/api/admin/avis/statistiques')
      .flush({ sentiments: { POSITIF: 3, NEUTRE: 1, NEGATIF: 0 }, nonAnalyses: 0, total: 4 });
    const el = await rafraichir(fixture);
    expect(el.querySelector('.total')?.textContent).toContain('4');

    const composant = fixture.componentInstance as any;
    composant.changerDebut('2026-12-10');
    http
      .expectOne('/api/admin/avis/statistiques?debut=2026-12-10')
      .flush({ sentiments: { POSITIF: 0, NEUTRE: 0, NEGATIF: 0 }, nonAnalyses: 0, total: 0 });
    expect((await rafraichir(fixture)).textContent).toContain('Aucun avis pour ce lieu ou cette période.');

    composant.changerFin('2026-12-01');
    expect((await rafraichir(fixture)).textContent).toContain('La fin de la période doit suivre son début.');
  });
});
