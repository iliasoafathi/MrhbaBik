import { CriteresVoyageRequest, VoyageGenereDto } from './planning.models';

const CLE = 'planning.brouillon';

/** Voyage généré par un visiteur, gardé le temps de la connexion ou de l'inscription pour ne pas le perdre. */
export interface BrouillonVoyage {
  criteres: CriteresVoyageRequest;
  voyage: VoyageGenereDto;
}

/** sessionStorage : le brouillon ne survit pas à la fermeture de l'onglet et n'est pas partagé entre onglets. */
export function memoriserBrouillon(brouillon: BrouillonVoyage): void {
  sessionStorage.setItem(CLE, JSON.stringify(brouillon));
}

/** Rend le brouillon une seule fois, puis l'efface. Un contenu illisible est ignoré. */
export function reprendreBrouillon(): BrouillonVoyage | null {
  const brut = sessionStorage.getItem(CLE);
  sessionStorage.removeItem(CLE);
  if (!brut) {
    return null;
  }
  try {
    const b = JSON.parse(brut) as BrouillonVoyage;
    return b?.criteres && b?.voyage ? b : null;
  } catch {
    return null;
  }
}
