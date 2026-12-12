/** Modèles alignés sur les DTO du back-end (package planning). */
import { Devise } from '../../core/auth/auth.models';
import { VilleDto } from '../dashboard/dashboard.models';

export type Standing = 'STANDARD' | 'RIAD_LUXE';
export type TypeCompagnon = 'SOLO' | 'COUPLE' | 'FAMILLE' | 'AMIS';
export type Thematique =
  | 'EXPERIENCE_COMPLETE'
  | 'HISTOIRE_PATRIMOINE'
  | 'SAFARI_CULINAIRE'
  | 'CULTURE_ARTISANAT'
  | 'NATURE_RANDONNEE'
  | 'DESERT_SAHARA'
  | 'LUXE_SPA';
export type PosteDepense = 'HEBERGEMENT' | 'RESTAURATION' | 'TRANSPORT_VISITES';
export type CategorieLieu = 'MOSQUEE' | 'MUSEE' | 'JARDIN' | 'CAFE' | 'RESTAURANT' | 'HOTEL';

export interface CriteresVoyageRequest {
  destinationPrincipaleId: number;
  etapeIds: number[];
  dureeJours: number;
  devise: Devise;
  standing: Standing;
  compagnons: TypeCompagnon;
  thematiques: Thematique[];
  budgetGlobal: number;
}

export interface LieuProgrammeDto {
  id: number;
  nom: string;
  categorie: CategorieLieu | null;
  monument: boolean;
  adresse: string | null;
  horaires: string | null;
  latitude: number;
  longitude: number;
}

export interface ActiviteProgrammeeDto {
  ordre: number;
  creneau: string;
  description: string;
  coutEstime: number;
  libre: boolean;
  lieu: LieuProgrammeDto | null;
}

export interface JourItineraireDto {
  numeroJour: number;
  titre: string;
  ville: VilleDto;
  coutJour: number;
  activites: ActiviteProgrammeeDto[];
}

export interface PosteBudgetDto {
  poste: PosteDepense;
  part: number;
  montant: number;
}

export interface BudgetDto {
  devise: Devise;
  budgetGlobal: number;
  budgetJournalier: number;
  repartition: PosteBudgetDto[];
}

export interface PlatDto {
  id: number;
  nom: string;
  description: string | null;
  imageUrl: string | null;
  ville: string;
}

export interface VoyageGenereDto {
  titre: string;
  dureeJours: number;
  devise: Devise;
  standing: Standing;
  compagnons: TypeCompagnon;
  thematiques: Thematique[];
  destinationPrincipale: VilleDto;
  etapes: VilleDto[];
  budget: BudgetDto;
  jours: JourItineraireDto[];
  plats: PlatDto[];
}

export const THEMATIQUES: readonly { valeur: Thematique; libelle: string; icone: string }[] = [
  { valeur: 'EXPERIENCE_COMPLETE', libelle: 'Expérience complète', icone: 'auto_awesome' },
  { valeur: 'HISTOIRE_PATRIMOINE', libelle: 'Histoire et patrimoine', icone: 'account_balance' },
  { valeur: 'CULTURE_ARTISANAT', libelle: 'Culture et artisanat', icone: 'palette' },
  { valeur: 'SAFARI_CULINAIRE', libelle: 'Safari culinaire', icone: 'restaurant' },
  { valeur: 'NATURE_RANDONNEE', libelle: 'Nature et randonnée', icone: 'hiking' },
  { valeur: 'DESERT_SAHARA', libelle: 'Désert et Sahara', icone: 'landscape' },
  { valeur: 'LUXE_SPA', libelle: 'Luxe et spa', icone: 'spa' },
];

export const STANDINGS: readonly { valeur: Standing; libelle: string }[] = [
  { valeur: 'STANDARD', libelle: 'Standard' },
  { valeur: 'RIAD_LUXE', libelle: 'Riad de luxe' },
];

export const COMPAGNONS: readonly { valeur: TypeCompagnon; libelle: string; icone: string }[] = [
  { valeur: 'SOLO', libelle: 'Seul', icone: 'person' },
  { valeur: 'COUPLE', libelle: 'En couple', icone: 'favorite' },
  { valeur: 'FAMILLE', libelle: 'En famille', icone: 'family_restroom' },
  { valeur: 'AMIS', libelle: 'Entre amis', icone: 'groups' },
];

export const POSTES: Record<PosteDepense, string> = {
  HEBERGEMENT: 'Hébergement',
  RESTAURATION: 'Restauration',
  TRANSPORT_VISITES: 'Transports et visites',
};

/** Voyage sauvegardé (EF-18, EF-19) : tout le programme en une réponse (consultation hors-ligne). */
export interface VoyageSauvegardeDto {
  id: number;
  dateCreation: string;
  estPartage: boolean;
  lienPartage: string | null;
  programme: VoyageGenereDto;
}

/** Ligne de la liste « Mes voyages ». */
export interface VoyageResumeDto {
  id: number;
  titre: string;
  dureeJours: number;
  destinationPrincipale: VilleDto;
  budgetGlobal: number;
  devise: Devise;
  dateCreation: string;
  estPartage: boolean;
}

export interface PartageDto {
  lienPartage: string;
}

/** Page Spring Data sérialisée (mode VIA_DTO). */
export interface Page<T> {
  content: T[];
  page: { size: number; number: number; totalElements: number; totalPages: number };
}
