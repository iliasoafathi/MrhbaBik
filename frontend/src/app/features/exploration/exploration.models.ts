/** Modèles alignés sur les DTO du back-end (package exploration). */

export type CategorieLieu = 'MOSQUEE' | 'MUSEE' | 'JARDIN' | 'CAFE' | 'RESTAURANT' | 'HOTEL';
/** Filtre de lieux : une catégorie, ou les monuments (qui n'ont pas de catégorie). */
export type FiltreLieu = CategorieLieu | 'MONUMENT';
export type StatutOuverture = 'OUVERT' | 'FERME' | 'INCONNU' | 'ACCES_RESERVE';
export type TypeActivite = 'VISITE_GUIDEE' | 'BILLET_MUSEE' | 'LOISIR' | 'TRANSFERT_TAXI';

export interface LieuProximiteDto {
  id: number;
  nom: string;
  categorie: CategorieLieu | null;
  monument: boolean;
  adresse: string | null;
  latitude: number;
  longitude: number;
  distanceMetres: number;
  horaires: string | null;
  statutOuverture: StatutOuverture;
}

export interface LieuDetailDto {
  id: number;
  nom: string;
  categorie: CategorieLieu | null;
  monument: boolean;
  adresse: string | null;
  ville: string;
  latitude: number;
  longitude: number;
  horaires: string | null;
  statutOuverture: StatutOuverture;
}

export interface FavoriDto {
  lieuId: number;
  nom: string;
  categorie: CategorieLieu | null;
  monument: boolean;
  adresse: string | null;
  latitude: number;
  longitude: number;
  horaires: string | null;
  statutOuverture: StatutOuverture;
  ville: string;
  dateAjout: string;
}

export interface ActiviteResumeDto {
  id: number;
  titre: string;
  type: TypeActivite;
  prix: number;
  devise: string;
  ville: string;
  partenaire: string;
}

export interface ActiviteDto {
  id: number;
  titre: string;
  type: TypeActivite;
  description: string | null;
  prix: number;
  devise: string;
  villeId: number;
  ville: string;
  partenaire: string;
  lienReservation: string;
}

/** Centre de la recherche : position GPS, ou centre d'une ville si la position n'est pas connue. */
export type CentreRecherche = { latitude: number; longitude: number } | { villeId: number };

export interface FiltresActivites {
  villeId?: number | null;
  type?: TypeActivite | null;
  prixMax?: number | null;
  recherche?: string | null;
}

export const FILTRES_LIEUX: { code: FiltreLieu | null; libelle: string; icone: string }[] = [
  { code: null, libelle: 'Tous', icone: 'apps' },
  { code: 'MONUMENT', libelle: 'Monuments', icone: 'account_balance' },
  { code: 'MOSQUEE', libelle: 'Mosquées', icone: 'mosque' },
  { code: 'MUSEE', libelle: 'Musées', icone: 'museum' },
  { code: 'JARDIN', libelle: 'Jardins', icone: 'park' },
  { code: 'CAFE', libelle: 'Cafés', icone: 'local_cafe' },
  { code: 'RESTAURANT', libelle: 'Restaurants', icone: 'restaurant' },
  { code: 'HOTEL', libelle: 'Hôtels', icone: 'hotel' },
];

export const TYPES_ACTIVITE: { code: TypeActivite; libelle: string; icone: string }[] = [
  { code: 'VISITE_GUIDEE', libelle: 'Visites guidées', icone: 'tour' },
  { code: 'BILLET_MUSEE', libelle: 'Billets', icone: 'confirmation_number' },
  { code: 'LOISIR', libelle: 'Loisirs', icone: 'surfing' },
  { code: 'TRANSFERT_TAXI', libelle: 'Transferts', icone: 'local_taxi' },
];

/** Libellé et icône d'un lieu (les monuments n'ont pas de catégorie). */
export function natureLieu(l: { monument: boolean; categorie: CategorieLieu | null }): {
  libelle: string;
  icone: string;
} {
  const code: FiltreLieu | null = l.monument ? 'MONUMENT' : l.categorie;
  const f = FILTRES_LIEUX.find((x) => x.code === code && code !== null);
  return f ? { libelle: f.libelle.replace(/s$/, ''), icone: f.icone } : { libelle: 'Lieu', icone: 'place' };
}

export function libelleTypeActivite(type: TypeActivite): string {
  const libelles: Record<TypeActivite, string> = {
    VISITE_GUIDEE: 'Visite guidée',
    BILLET_MUSEE: 'Billet',
    LOISIR: 'Loisir',
    TRANSFERT_TAXI: 'Transfert',
  };
  return libelles[type];
}

export function iconeTypeActivite(type: TypeActivite): string {
  return TYPES_ACTIVITE.find((t) => t.code === type)?.icone ?? 'local_activity';
}

/** Page d'un lieu : fiche culturelle pour un monument, détail Explorer sinon. */
export function lienLieu(id: number, monument: boolean): string {
  return monument ? `/monuments/${id}` : `/explorer/lieux/${id}`;
}

/** « 850 m », « 1,2 km », « 12 km ». */
export function formaterDistance(metres: number): string {
  if (metres < 1000) {
    return `${Math.round(metres / 10) * 10} m`;
  }
  const km = metres / 1000;
  return `${km < 10 ? km.toFixed(1).replace('.', ',') : Math.round(km)} km`;
}

/** « 2 km », « 500 m ». */
export function formaterRayon(metres: number): string {
  return metres < 1000 ? `${metres} m` : `${metres / 1000} km`;
}
