package ma.pfa.tourisme.planning.entity;

/** Postes de dépense avec leur part fixe du budget (répartition 40/30/30). */
public enum PosteDepense {
    HEBERGEMENT(0.40),
    RESTAURATION(0.30),
    TRANSPORT_VISITES(0.30);

    private final double part;

    PosteDepense(double part) {
        this.part = part;
    }

    public double getPart() {
        return part;
    }
}
