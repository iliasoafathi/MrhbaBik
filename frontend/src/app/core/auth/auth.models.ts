/** Modèles alignés sur les DTO du back-end (package compte). */

export type Role = 'VOYAGEUR' | 'ADMIN';

export type Devise = 'MAD' | 'EUR' | 'USD' | 'GBP' | 'SAR' | 'AED';

export const DEVISES: readonly Devise[] = ['MAD', 'EUR', 'USD', 'GBP', 'SAR', 'AED'];

export interface ProfilDto {
  id: number;
  nom: string;
  prenom: string;
  email: string;
  role: Role;
  dateInscription: string;
  langue: string | null;
  devisePreferee: Devise | null;
}

export interface AuthResponse {
  token: string;
  profil: ProfilDto;
}

export interface ConnexionRequest {
  email: string;
  motDePasse: string;
}

export interface InscriptionRequest {
  nom: string;
  prenom: string;
  email: string;
  motDePasse: string;
  langue: string | null;
  devisePreferee: Devise | null;
}

export interface ModificationProfilRequest {
  nom: string;
  prenom: string;
  langue: string | null;
  devisePreferee: Devise | null;
}

/** Corps d'erreur renvoyé par l'API : {code, message}. */
export interface ErreurApi {
  code: string;
  message: string;
}
