import { AuthResponse, ProfilDto } from './auth.models';

/** Jeton JWT factice (signature non valide) dont l'expiration est contrôlée, pour les tests. */
export function jetonFactice(expDansSecondes = 3600): string {
  const encoder = (o: object) => btoa(JSON.stringify(o)).replace(/=+$/, '').replace(/\+/g, '-').replace(/\//g, '_');
  const exp = Math.floor(Date.now() / 1000) + expDansSecondes;
  return `${encoder({ alg: 'HS256' })}.${encoder({ sub: 'claire@exemple.ma', exp })}.signature`;
}

export function profilFactice(surcharge: Partial<ProfilDto> = {}): ProfilDto {
  return {
    id: 1,
    nom: 'Martin',
    prenom: 'Claire',
    email: 'claire@exemple.ma',
    role: 'VOYAGEUR',
    dateInscription: '2026-12-01T10:00:00',
    langue: 'fr',
    devisePreferee: 'EUR',
    ...surcharge,
  };
}

export function reponseFactice(surcharge: Partial<ProfilDto> = {}): AuthResponse {
  return { token: jetonFactice(), profil: profilFactice(surcharge) };
}
