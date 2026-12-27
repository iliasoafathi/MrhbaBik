import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Planifier, dureeMinimale, resumeDuree } from './planifier';

describe('dureeMinimale et resumeDuree', () => {
  it('impose au moins un jour par ville, dans la limite de 14', () => {
    expect(dureeMinimale(0)).toBe(1);
    expect(dureeMinimale(2)).toBe(3);
    expect(dureeMinimale(20)).toBe(14);
  });

  it('résume la durée en jours et nuits', () => {
    expect(resumeDuree(1)).toBe('1 jour');
    expect(resumeDuree(2)).toBe('2 jours, 1 nuit');
    expect(resumeDuree(7)).toBe('7 jours, 6 nuits');
  });
});

describe('Planifier', () => {

  function creer() {
    TestBed.configureTestingModule({
      imports: [Planifier],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    localStorage.clear();
    const fixture = TestBed.createComponent(Planifier);
    const http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
    http.expectOne('/api/villes').flush([
      { id: 1, nom: 'Marrakech', region: 'Marrakech-Safi', latitude: 31.6295, longitude: -7.9811 },
      { id: 2, nom: 'Fès', region: 'Fès-Meknès', latitude: 34.0331, longitude: -5.0003 },
      { id: 3, nom: 'Meknès', region: 'Fès-Meknès', latitude: 33.8935, longitude: -5.5473 },
    ]);
    fixture.detectChanges();
    // Accès aux membres protégés pour le test
    return { fixture, http, c: fixture.componentInstance as unknown as Record<string, any> };
  }

  it('garde l’ordre des étapes, retire la ville principale des étapes et allonge la durée si besoin', () => {
    const { c } = creer();
    c['destination'].controls.destinationPrincipaleId.setValue(1);
    c['duree'].controls.dureeJours.setValue(1);
    c['basculerEtape'](3);
    c['basculerEtape'](2);
    expect(c['destination'].controls.etapeIds.value).toEqual([3, 2]);
    expect(c['duree'].controls.dureeJours.value).toBe(3);

    c['destination'].controls.destinationPrincipaleId.setValue(3);
    expect(c['destination'].controls.etapeIds.value).toEqual([2]);
  });

  it('envoie les critères complets et affiche le programme', () => {
    const { fixture, http, c } = creer();
    c['destination'].controls.destinationPrincipaleId.setValue(1);
    c['basculerEtape'](2);
    c['duree'].controls.dureeJours.setValue(4);
    c['basculerThematique']('HISTOIRE_PATRIMOINE');
    c['style'].controls.budgetGlobal.setValue(4000);

    c['generer']();
    const req = http.expectOne('/api/voyages/generer');
    expect(req.request.body).toEqual({
      destinationPrincipaleId: 1,
      etapeIds: [2],
      dureeJours: 4,
      devise: 'MAD',
      standing: 'STANDARD',
      compagnons: 'COUPLE',
      thematiques: ['HISTOIRE_PATRIMOINE'],
      budgetGlobal: 4000,
    });
    req.flush({
      titre: 'Marrakech et Fès · 4 jours',
      dureeJours: 4,
      devise: 'MAD',
      standing: 'STANDARD',
      compagnons: 'COUPLE',
      thematiques: ['HISTOIRE_PATRIMOINE'],
      destinationPrincipale: { id: 1, nom: 'Marrakech', region: null, latitude: 31.6295, longitude: -7.9811 },
      etapes: [{ id: 2, nom: 'Fès', region: null, latitude: 34.0331, longitude: -5.0003 }],
      budget: {
        devise: 'MAD',
        budgetGlobal: 4000,
        budgetJournalier: 1000,
        repartition: [{ poste: 'HEBERGEMENT', part: 0.4, montant: 1600 }],
      },
      jours: [
        {
          numeroJour: 1,
          titre: 'Jour 1 · Marrakech',
          ville: { id: 1, nom: 'Marrakech', region: null, latitude: 31.6295, longitude: -7.9811 },
          coutJour: 0,
          activites: [
            { ordre: 1, creneau: 'Matin', description: 'Demi-journée libre : temps de repos', coutEstime: 0, libre: true, lieu: null },
          ],
        },
      ],
      plats: [],
    });
    fixture.detectChanges();

    const texte = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(texte).toContain('Marrakech et Fès · 4 jours');
    expect(texte).toContain('Demi-journée libre : temps de repos');
    expect(texte).toContain('Libre');
    // Visiteur : aperçu flouté et voyage gardé pour la connexion.
    expect((fixture.nativeElement as HTMLElement).querySelector('.invitation')).not.toBeNull();
    expect(sessionStorage.getItem('planning.brouillon')).not.toBeNull();
    sessionStorage.clear();
  });

  it('ne génère rien sans thématique ni budget', () => {
    const { http, c } = creer();
    c['destination'].controls.destinationPrincipaleId.setValue(1);
    c['generer']();
    http.expectNone('/api/voyages/generer');
  });
});
