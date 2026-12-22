import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { PositionService, ResultatPosition } from '../../../core/position/position.service';
import { ReconnaissanceDto } from '../reconnaissance.models';
import { ScannerStore } from '../scanner.store';
import { Scanner } from './scanner';

const SUGGESTIONS: ReconnaissanceDto['suggestions'] = [
  { id: 10, nom: 'Tour Hassan', ville: 'Rabat', distanceMetres: 120, statutOuverture: 'OUVERT' },
];

describe('Scanner', () => {
  let fixture: ComponentFixture<Scanner>;
  let http: HttpTestingController;
  let store: ScannerStore;
  let position: ResultatPosition;

  beforeEach(() => {
    localStorage.clear();
    URL.createObjectURL = vi.fn(() => 'blob:photo');
    URL.revokeObjectURL = vi.fn();
    position = { etat: 'ok', latitude: 34.02, longitude: -6.82 };
    TestBed.configureTestingModule({
      imports: [Scanner],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        { provide: PositionService, useValue: { obtenir: () => Promise.resolve(position) } },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    store = TestBed.inject(ScannerStore);
  });

  async function ouvrirAvecPhoto(): Promise<void> {
    store.definirPhoto(new Blob(['x'], { type: 'image/jpeg' }));
    fixture = TestBed.createComponent(Scanner);
    fixture.detectChanges();
    http.expectOne('/api/villes').flush([]);
    await fixture.whenStable();
    fixture.detectChanges();
  }

  const page = () => fixture.nativeElement as HTMLElement;
  const texte = () => page().textContent ?? '';
  const bouton = (libelle: string) =>
    [...page().querySelectorAll('button')].find((b) =>
      b.textContent?.includes(libelle),
    ) as HTMLButtonElement;

  function identifier(reponse: ReconnaissanceDto): void {
    bouton('Identifier le monument').click();
    http.expectOne('/api/reconnaissances').flush(reponse);
    fixture.detectChanges();
  }

  it('affiche un aperçu et attend la confirmation avant tout envoi', async () => {
    await ouvrirAvecPhoto();
    expect(page().querySelector('img.apercu')).not.toBeNull();
    expect(texte()).toContain('Près de ma position');
    http.expectNone('/api/reconnaissances');
  });

  it('affiche la fiche culturelle du monument reconnu', async () => {
    await ouvrirAvecPhoto();
    identifier({
      statut: 'RECONNU',
      scoreConfiance: 0.94,
      suggestions: [],
      fiche: {
        id: 10,
        nom: 'Tour Hassan',
        ville: 'Rabat',
        adresse: null,
        latitude: 34.02,
        longitude: -6.82,
        histoire: 'Minaret inachevé.',
        epoque: 'Fin du XIIe siècle',
        styleArchitectural: 'Almohade',
        horaires: null,
        statutOuverture: 'ACCES_RESERVE',
      },
    });
    for (const attendu of [
      '94 %',
      'Tour Hassan',
      'Minaret inachevé.',
      'Almohade',
      'Accès réservé',
    ]) {
      expect(texte()).toContain(attendu);
    }
    expect(bouton('Ajouter aux favoris')).toBeTruthy();
  });

  it("propose un choix manuel si le monument n'est pas reconnu", async () => {
    await ouvrirAvecPhoto();
    identifier({
      statut: 'NON_RECONNU',
      scoreConfiance: 0.2,
      fiche: null,
      suggestions: SUGGESTIONS,
    });
    expect(texte()).toContain('Monument non reconnu');
    expect(page().querySelector('a[href="/monuments/10"]')).not.toBeNull();
  });

  it("reste utilisable quand le service d'IA est indisponible", async () => {
    await ouvrirAvecPhoto();
    identifier({
      statut: 'SERVICE_INDISPONIBLE',
      scoreConfiance: null,
      fiche: null,
      suggestions: SUGGESTIONS,
    });
    expect(texte()).toContain('Reconnaissance indisponible');
    expect(texte()).toContain('Tour Hassan');
    bouton('Réessayer avec cette photo').click();
    fixture.detectChanges();
    expect(bouton('Identifier le monument').disabled).toBe(false);
  });

  it('demande une ville si le GPS est refusé', async () => {
    position = { etat: 'refusee' };
    await ouvrirAvecPhoto();
    expect(texte()).toContain("refusé l'accès à votre position");
    expect(bouton('Identifier le monument').disabled).toBe(true);
  });

  it("affiche l'erreur du serveur et garde la photo", async () => {
    await ouvrirAvecPhoto();
    bouton('Identifier le monument').click();
    http
      .expectOne('/api/reconnaissances')
      .flush(
        { code: 'REQUETE_INVALIDE', message: 'Photo illisible.' },
        { status: 400, statusText: '' },
      );
    fixture.detectChanges();
    expect(texte()).toContain('Photo illisible.');
    expect(store.photo()).not.toBeNull();
  });

  it('libère la photo en recommençant', async () => {
    await ouvrirAvecPhoto();
    bouton('Changer de photo').click();
    expect(store.photo()).toBeNull();
    expect(URL.revokeObjectURL).toHaveBeenCalledWith('blob:photo');
  });
});
