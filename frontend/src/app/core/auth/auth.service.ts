import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import {
  AuthResponse,
  ConnexionRequest,
  ErreurApi,
  InscriptionRequest,
  ProfilDto,
} from './auth.models';

const CLE_JETON = 'auth.jeton';
const CLE_PROFIL = 'auth.profil';

/**
 * Session côté client : jeton JWT (24 h, sans refresh) et profil, conservés dans localStorage.
 * La déconnexion supprime simplement le jeton (API stateless).
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);

  private readonly jeton = signal<string | null>(null);
  private readonly profil = signal<ProfilDto | null>(null);

  readonly utilisateur = this.profil.asReadonly();
  readonly estConnecte = computed(() => this.jeton() !== null);
  readonly estAdmin = computed(() => this.profil()?.role === 'ADMIN');

  constructor() {
    this.restaurer();
  }

  get token(): string | null {
    // Le jeton peut expirer pendant l'utilisation : on le vérifie à chaque lecture.
    const jeton = this.jeton();
    if (jeton && estExpire(jeton)) {
      this.deconnexion();
      return null;
    }
    return jeton;
  }

  connexion(requete: ConnexionRequest): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>('/api/auth/connexion', requete)
      .pipe(tap((r) => this.ouvrirSession(r)));
  }

  inscription(requete: InscriptionRequest): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>('/api/auth/inscription', requete)
      .pipe(tap((r) => this.ouvrirSession(r)));
  }

  deconnexion(): void {
    localStorage.removeItem(CLE_JETON);
    localStorage.removeItem(CLE_PROFIL);
    this.jeton.set(null);
    this.profil.set(null);
  }

  /** Met à jour le profil en mémoire après une modification. */
  mettreAJourProfil(profil: ProfilDto): void {
    localStorage.setItem(CLE_PROFIL, JSON.stringify(profil));
    this.profil.set(profil);
  }

  private ouvrirSession({ token, profil }: AuthResponse): void {
    localStorage.setItem(CLE_JETON, token);
    this.jeton.set(token);
    this.mettreAJourProfil(profil);
  }

  private restaurer(): void {
    const jeton = localStorage.getItem(CLE_JETON);
    const profil = localStorage.getItem(CLE_PROFIL);
    if (!jeton || !profil || estExpire(jeton)) {
      this.deconnexion();
      return;
    }
    try {
      this.profil.set(JSON.parse(profil) as ProfilDto);
      this.jeton.set(jeton);
    } catch {
      this.deconnexion();
    }
  }
}

/** Lit la date d'expiration (claim exp) sans vérifier la signature : seul le serveur fait foi. */
export function estExpire(jeton: string): boolean {
  try {
    const charge = jeton.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const { exp } = JSON.parse(atob(charge)) as { exp?: number };
    return typeof exp !== 'number' || exp * 1000 <= Date.now();
  } catch {
    return true;
  }
}

/** Message lisible à partir d'une erreur HTTP de l'API. */
export function messageErreur(erreur: unknown, parDefaut = 'Une erreur est survenue. Réessayez.'): string {
  if (erreur instanceof HttpErrorResponse) {
    if (erreur.status === 0) {
      return 'Serveur injoignable. Vérifiez votre connexion.';
    }
    const corps = erreur.error as Partial<ErreurApi> | null;
    if (corps?.message) {
      return corps.message;
    }
  }
  return parDefaut;
}
