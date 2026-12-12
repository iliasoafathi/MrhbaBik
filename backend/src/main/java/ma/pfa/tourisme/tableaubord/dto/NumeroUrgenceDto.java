package ma.pfa.tourisme.tableaubord.dto;

/** Numéro d'urgence (EF-10). {@code ville} null : numéro national. */
public record NumeroUrgenceDto(Long id, String service, String numero, String ville) {
}
