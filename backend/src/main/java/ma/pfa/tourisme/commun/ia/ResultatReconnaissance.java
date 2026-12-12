package ma.pfa.tourisme.commun.ia;

/**
 * Réponse du service IA à une photo.
 *
 * @param codeMonument   code du monument reconnu, ou null si aucun candidat ne correspond
 * @param scoreConfiance probabilité du meilleur candidat, entre 0 et 1
 */
public record ResultatReconnaissance(String codeMonument, double scoreConfiance) {
}
