import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MatDialog } from '@angular/material/dialog';
import { ActivatedRoute, Router, convertToParamMap } from '@angular/router';
import { of } from 'rxjs';
import { AuthService } from '../../../core/auth/auth.service';
import { AvisDto, Sentiment } from '../avis.models';
import { BlocAvis } from './bloc-avis';

const avis = (id: number, sentiment: Sentiment | null): AvisDto => ({
  id,
  auteur: 'Claire M.',
  note: 4,
  texte: `Texte de l'avis ${id}`,
  date: '2026-12-26T11:00:00',
  sentiment,
});

describe('BlocAvis', () => {
  let fixture: ComponentFixture<BlocAvis>;
  let http: HttpTestingController;
  let role: 'VISITEUR' | 'VOYAGEUR' | 'ADMIN';
  let parametres: Record<string, string>;

  beforeEach(() => {
    role = 'VISITEUR';
    parametres = {};
    TestBed.configureTestingModule({
      imports: [BlocAvis],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          provide: AuthService,
          useValue: {
            estConnecte: () => role !== 'VISITEUR',
            estAdmin: () => role === 'ADMIN',
            get token() {
              return role === 'VISITEUR' ? null : 'jeton';
            },
          },
        },
        {
          provide: ActivatedRoute,
          useFactory: () => ({ snapshot: { queryParamMap: convertToParamMap(parametres) } }),
        },
      ],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  const page = () => fixture.nativeElement as HTMLElement;
  const texte = () => page().textContent ?? '';
  const bouton = (libelle: string) =>
    [...page().querySelectorAll('button')].find((b) =>
      b.textContent?.includes(libelle),
    ) as HTMLButtonElement;

  function repondreListe(url: string, contenu: AvisDto[], totalPages = 1, numero = 0): void {
    http.expectOne(url).flush({
      content: contenu,
      page: { size: 10, number: numero, totalElements: contenu.length, totalPages },
    });
    fixture.detectChanges();
  }

  function ouvrir(contenu: AvisDto[], totalPages = 1, mien?: AvisDto | null): void {
    fixture = TestBed.createComponent(BlocAvis);
    fixture.componentRef.setInput('lieuId', 7);
    fixture.componentRef.setInput('pageLieu', '/explorer/lieux/7');
    fixture.detectChanges();
    http
      .expectOne('/api/lieux/7/avis/resume')
      .flush({ noteMoyenne: contenu.length ? 4.25 : null, nombreAvis: contenu.length });
    if (mien !== undefined) {
      http.expectOne('/api/lieux/7/avis/mien').flush(mien);
    }
    repondreListe('/api/lieux/7/avis?page=0', contenu, totalPages);
  }

  it('affiche la moyenne et un badge avec icône et texte pour chaque sentiment', () => {
    ouvrir([avis(1, 'POSITIF'), avis(2, 'NEUTRE'), avis(3, 'NEGATIF'), avis(4, null)]);
    expect(texte()).toMatch(/4[.,]3/);
    const badges = [...page().querySelectorAll('app-badge-sentiment')];
    ['Positif', 'Neutre', 'Négatif', 'Non analysé'].forEach((libelle, i) => {
      expect(badges[i].textContent).toContain(libelle);
      expect(badges[i].querySelector('mat-icon')?.textContent).toBeTruthy();
    });
  });

  it('filtre par sentiment et charge la page suivante', () => {
    ouvrir([avis(1, 'POSITIF')], 2);
    bouton('Afficher plus').click();
    repondreListe('/api/lieux/7/avis?page=1', [avis(2, null)], 2, 1);
    expect(page().querySelectorAll('li').length).toBe(2);

    bouton('Négatif').click();
    repondreListe('/api/lieux/7/avis?page=0&sentiment=NEGATIF', []);
    expect(texte()).toContain('Aucun avis avec ce sentiment');
  });

  it('envoie un visiteur vers la connexion, avec retour au lieu', () => {
    const navigation = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    ouvrir([]);
    bouton('Donner mon avis').click();
    expect(navigation).toHaveBeenCalledWith(['/connexion'], {
      queryParams: { retour: '/explorer/lieux/7?avis=1' },
    });
  });

  it('au retour de la connexion, ouvre le formulaire et publie', () => {
    role = 'VOYAGEUR';
    parametres = { avis: '1' };
    ouvrir([], 1, null);

    bouton('Publier').click(); // vide : rien n'est envoyé
    fixture.detectChanges();
    expect(texte()).toContain('Choisissez une note');

    (page().querySelectorAll('input[type=radio]')[4] as HTMLInputElement).click();
    const zone = page().querySelector('textarea')!;
    zone.value = '  Un jardin magnifique  ';
    zone.dispatchEvent(new Event('input'));
    bouton('Publier').click();
    const envoi = http.expectOne('/api/lieux/7/avis');
    expect(envoi.request.body).toEqual({ note: 5, texte: 'Un jardin magnifique' });
    envoi.flush({ avis: avis(1, 'POSITIF'), resume: { noteMoyenne: 4, nombreAvis: 1 } });
    repondreListe('/api/lieux/7/avis?page=0', [avis(1, 'POSITIF')]);
    expect(texte()).toContain('Votre avis a été publié');
    expect(bouton('Donner mon avis')).toBeUndefined();
  });

  it('supprime son avis après confirmation', () => {
    role = 'VOYAGEUR';
    vi.spyOn(TestBed.inject(MatDialog), 'open').mockReturnValue({
      afterClosed: () => of(true),
    } as ReturnType<MatDialog['open']>);
    ouvrir([avis(1, null)], 1, avis(1, null));

    bouton('Supprimer').click();
    http.expectOne('/api/avis/1').flush(null);
    http.expectOne('/api/lieux/7/avis/resume').flush({ noteMoyenne: null, nombreAvis: 0 });
    repondreListe('/api/lieux/7/avis?page=0', []);
    expect(texte()).toContain('Votre avis a été supprimé');
    expect(bouton('Donner mon avis')).toBeTruthy();
  });

  it("ne propose rien à écrire à l'administrateur", () => {
    role = 'ADMIN';
    ouvrir([avis(1, 'POSITIF')]);
    expect(bouton('Donner mon avis')).toBeUndefined();
    expect(bouton('Supprimer')).toBeUndefined();
  });
});
