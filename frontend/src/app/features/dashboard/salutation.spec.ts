import { salutation } from './salutation';

describe('salutation', () => {
  const a = (heure: number) => new Date(2026, 11, 12, heure, 30);

  it('dit Bonjour de 5 h à 18 h', () => {
    expect(salutation(a(5))).toBe('Bonjour');
    expect(salutation(a(17))).toBe('Bonjour');
  });

  it('dit Bonsoir le soir et la nuit', () => {
    expect(salutation(a(18))).toBe('Bonsoir');
    expect(salutation(a(2))).toBe('Bonsoir');
  });

  it('ajoute le prénom du voyageur connecté', () => {
    expect(salutation(a(9), 'Claire')).toBe('Bonjour Claire');
    expect(salutation(a(9), null)).toBe('Bonjour');
  });
});
