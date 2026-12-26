/** Modèles alignés sur les DTO du back-end (package avis). */

export type Sentiment = 'POSITIF' | 'NEUTRE' | 'NEGATIF';

export interface AvisDto {
  id: number;
  auteur: string;
  note: number;
  texte: string;
  date: string;
  /** null : avis publié pendant une panne de l'IA, pas encore analysé. */
  sentiment: Sentiment | null;
}

export interface ResumeAvisDto {
  noteMoyenne: number | null;
  nombreAvis: number;
}

export interface AvisPublieDto {
  avis: AvisDto;
  resume: ResumeAvisDto;
}

export interface AvisRequest {
  note: number;
  texte: string;
}

export const TEXTE_MIN = 10;
export const TEXTE_MAX = 1000;
