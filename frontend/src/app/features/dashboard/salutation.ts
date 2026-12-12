/** Salutation selon l'heure locale (EF-06) : « Bonjour » de 5 h à 18 h, « Bonsoir » sinon. */
export function salutation(date: Date, prenom?: string | null): string {
  const heure = date.getHours();
  const mot = heure >= 5 && heure < 18 ? 'Bonjour' : 'Bonsoir';
  return prenom ? `${mot} ${prenom}` : mot;
}
