import { cheminInterne } from './connexion';

describe('cheminInterne', () => {
  it('accepte un chemin interne', () => {
    expect(cheminInterne('/profil')).toBe('/profil');
    expect(cheminInterne('/profil?onglet=1')).toBe('/profil?onglet=1');
  });

  it("renvoie à l'accueil pour une valeur absente ou externe", () => {
    expect(cheminInterne(null)).toBe('/');
    expect(cheminInterne('')).toBe('/');
    expect(cheminInterne('https://exemple.com')).toBe('/');
    expect(cheminInterne('//exemple.com')).toBe('/');
    expect(cheminInterne('/\\exemple.com')).toBe('/');
  });
});
