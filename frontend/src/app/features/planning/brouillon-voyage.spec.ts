import { BrouillonVoyage, memoriserBrouillon, reprendreBrouillon } from './brouillon-voyage';

const BROUILLON = {
  criteres: { destinationPrincipaleId: 1, dureeJours: 3 },
  voyage: { titre: 'Séjour à Marrakech' },
} as unknown as BrouillonVoyage;

describe('brouillon de voyage', () => {
  beforeEach(() => sessionStorage.clear());

  it('rend le voyage mémorisé une seule fois', () => {
    memoriserBrouillon(BROUILLON);

    expect(reprendreBrouillon()).toEqual(BROUILLON);
    expect(reprendreBrouillon()).toBeNull();
  });

  it('ignore un contenu illisible ou incomplet', () => {
    sessionStorage.setItem('planning.brouillon', '{pas du json');
    expect(reprendreBrouillon()).toBeNull();

    sessionStorage.setItem('planning.brouillon', JSON.stringify({ voyage: {} }));
    expect(reprendreBrouillon()).toBeNull();
  });
});
