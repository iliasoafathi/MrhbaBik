package ma.pfa.tourisme.compte.dto;

/** Réponse d'inscription / connexion : jeton JWT et profil (qui porte le rôle). */
public record AuthResponse(String token, ProfilDto profil) {
}
