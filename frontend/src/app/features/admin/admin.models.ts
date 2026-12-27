import { Devise } from '../../core/auth/auth.models';
import { Sentiment } from '../avis/avis.models';
import { CategorieLieu, TypeActivite } from '../exploration/exploration.models';

/** Modèles alignés sur les DTO d'administration du back-end (packages admin et avis). */

export interface LieuAdminRequest {
  nom: string;
  categorie: CategorieLieu;
  adresse: string | null;
  latitude: number;
  longitude: number;
  horaires: string | null;
  villeId: number;
}

export interface MonumentAdminRequest {
  nom: string;
  adresse: string | null;
  latitude: number;
  longitude: number;
  horaires: string | null;
  villeId: number;
  histoire: string | null;
  epoque: string | null;
  styleArchitectural: string | null;
  codeApiVision: string;
  nomAnglais: string | null;
}

export interface ActiviteAdminRequest {
  titre: string;
  type: TypeActivite;
  description: string | null;
  prix: number;
  devise: Devise;
  lienReservation: string;
  villeId: number;
  partenaireId: number;
}

export interface EvenementAdminRequest {
  titre: string;
  description: string | null;
  dateDebut: string;
  dateFin: string | null;
  villeId: number | null;
}

export interface NumeroUrgenceAdminRequest {
  service: string;
  numero: string;
  villeId: number | null;
}

export interface PlatAdminRequest {
  nom: string;
  description: string | null;
  imageUrl: string | null;
  villeId: number;
}

interface Identite {
  id: number;
  ville: string | null;
}

export type LieuAdminDto = LieuAdminRequest & Identite;
export type MonumentAdminDto = MonumentAdminRequest & Identite;
export type ActiviteAdminDto = ActiviteAdminRequest & Identite & { partenaire: string };
export type EvenementAdminDto = EvenementAdminRequest & Identite;
export type NumeroUrgenceAdminDto = NumeroUrgenceAdminRequest & Identite;
export type PlatAdminDto = PlatAdminRequest & Identite;

export type ElementContenu =
  | LieuAdminDto
  | MonumentAdminDto
  | ActiviteAdminDto
  | EvenementAdminDto
  | NumeroUrgenceAdminDto
  | PlatAdminDto;

export type RequeteContenu =
  | LieuAdminRequest
  | MonumentAdminRequest
  | ActiviteAdminRequest
  | EvenementAdminRequest
  | NumeroUrgenceAdminRequest
  | PlatAdminRequest;

export type Ressource = 'lieux' | 'monuments' | 'activites' | 'evenements' | 'numeros-urgence' | 'plats';

export interface PartenaireDto {
  id: number;
  nom: string;
  siteWeb: string | null;
}

export interface FiltresContenu {
  recherche?: string;
  villeId?: number | null;
  page?: number;
}

export interface AvisAdminDto {
  id: number;
  auteur: string;
  note: number;
  texte: string;
  date: string;
  sentiment: Sentiment | null;
  scoreSentiment: number | null;
  lieuId: number;
  lieu: string;
  monument: boolean;
  ville: string;
}

export interface StatistiquesAvisDto {
  sentiments: Record<Sentiment, number>;
  nonAnalyses: number;
  total: number;
}

export interface LieuAvecAvisDto {
  id: number;
  nom: string;
  ville: string;
  nombreAvis: number;
}

export interface FiltresStatistiques {
  lieuId?: number | null;
  /** Jour inclus, au format AAAA-MM-JJ. */
  debut?: string | null;
  fin?: string | null;
}
