import { StatutOuverture } from '../exploration/exploration.models';

/** Modèles alignés sur les DTO du back-end (packages reconnaissance et exploration). */

export type StatutReconnaissance =
  'RECONNU' | 'NON_RECONNU' | 'AUCUN_MONUMENT_PROCHE' | 'SERVICE_INDISPONIBLE';

export interface FicheMonumentDto {
  id: number;
  nom: string;
  ville: string;
  adresse: string | null;
  latitude: number;
  longitude: number;
  histoire: string | null;
  epoque: string | null;
  styleArchitectural: string | null;
  horaires: string | null;
  statutOuverture: StatutOuverture;
}

export interface MonumentProcheDto {
  id: number;
  nom: string;
  ville: string;
  /** Null quand la recherche part d'une ville. */
  distanceMetres: number | null;
  statutOuverture: StatutOuverture;
}

export interface ReconnaissanceDto {
  statut: StatutReconnaissance;
  scoreConfiance: number | null;
  fiche: FicheMonumentDto | null;
  suggestions: MonumentProcheDto[];
}
