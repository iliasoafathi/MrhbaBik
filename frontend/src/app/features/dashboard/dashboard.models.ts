/** Modèles alignés sur les DTO du back-end (package tableaubord). */

export type TypeService = 'TRANSPORT' | 'ESIM' | 'ASSURANCE' | 'LOCATION';

export interface VilleDto {
  id: number;
  nom: string;
  region: string | null;
  /** Centre de la ville. */
  latitude: number;
  longitude: number;
}

export interface MeteoDto {
  disponible: boolean;
  temperature: number | null;
  codeMeteo: number | null;
  libelle: string | null;
  icone: string | null;
  vent: number | null;
  estJour: boolean | null;
  source: string;
  sourceUrl: string;
}

export interface LieuSuggereDto {
  id: number;
  nom: string;
  adresse: string | null;
  horaires: string | null;
}

export interface SuggestionDto {
  code: string;
  titre: string;
  description: string;
  icone: string;
  lieux: LieuSuggereDto[];
}

export interface TableauDeBordDto {
  ville: VilleDto;
  distanceKm: number | null;
  positionParDefaut: boolean;
  meteo: MeteoDto;
  raisonSuggestions: string;
  suggestions: SuggestionDto[];
}

export interface ServiceVoyageurDto {
  id: number;
  nom: string;
  type: TypeService;
  lienExterne: string;
  partenaire: string;
}

export interface NumeroUrgenceDto {
  id: number;
  service: string;
  numero: string;
  ville: string | null;
}

export interface EvenementResumeDto {
  id: number;
  titre: string;
  dateDebut: string;
  dateFin: string | null;
  ville: string | null;
}

export interface EvenementDto {
  id: number;
  titre: string;
  description: string | null;
  dateDebut: string;
  dateFin: string | null;
  ville: VilleDto | null;
}

/** Page renvoyée par Spring Data (PagedModel). */
export interface PageDto<T> {
  content: T[];
  page: { size: number; number: number; totalElements: number; totalPages: number };
}
