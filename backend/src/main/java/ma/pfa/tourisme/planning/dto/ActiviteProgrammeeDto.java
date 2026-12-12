package ma.pfa.tourisme.planning.dto;

/** Activité d'un créneau. {@code libre} : aucun lieu imposé (demi-journée ou repas libre). */
public record ActiviteProgrammeeDto(int ordre, String creneau, String description, double coutEstime,
                                    boolean libre, LieuProgrammeDto lieu) {
}
