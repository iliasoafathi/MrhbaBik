package ma.pfa.tourisme.planning.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.commun.erreur.RequeteInvalideException;
import ma.pfa.tourisme.exploration.entity.CategorieLieu;
import ma.pfa.tourisme.exploration.entity.Lieu;
import ma.pfa.tourisme.exploration.entity.Monument;
import ma.pfa.tourisme.exploration.service.Horaires;
import ma.pfa.tourisme.exploration.entity.Plat;
import ma.pfa.tourisme.exploration.entity.Ville;
import ma.pfa.tourisme.exploration.repository.LieuRepository;
import ma.pfa.tourisme.exploration.repository.PlatRepository;
import ma.pfa.tourisme.exploration.repository.VilleRepository;
import ma.pfa.tourisme.planning.dto.CriteresVoyageRequest;
import ma.pfa.tourisme.planning.entity.ActiviteProgrammee;
import ma.pfa.tourisme.planning.entity.JourItineraire;
import ma.pfa.tourisme.planning.entity.Thematique;
import ma.pfa.tourisme.planning.entity.Voyage;
import org.springframework.stereotype.Component;

/**
 * Génère un programme jour par jour (EF-15) : répartit les jours entre les villes, puis les lieux de chaque
 * ville par créneau selon les thématiques. Déterministe : mêmes critères, même programme. Un lieu n'est
 * jamais proposé deux fois ; quand les lieux manquent, le créneau devient une demi-journée ou un repas libre.
 * Le voyage renvoyé n'est pas sauvegardé (pas de voyageur).
 */
@Component
@RequiredArgsConstructor
public class MoteurItineraire {

    private final VilleRepository villeRepository;
    private final LieuRepository lieuRepository;
    private final PlatRepository platRepository;
    private final Clock horloge;

    /** Types de visite proposés le matin et l'après-midi, dans l'ordre d'alternance. */
    enum TypeVisite {
        MONUMENT("Visite : "), MUSEE("Visite : "), JARDIN("Balade : "), CAFE("Pause gourmande : "), HOTEL("Détente : ");

        final String prefixe;

        TypeVisite(String prefixe) {
            this.prefixe = prefixe;
        }
    }

    static final Map<Thematique, Set<TypeVisite>> VISITES_PAR_THEMATIQUE = new EnumMap<>(Map.of(
            Thematique.EXPERIENCE_COMPLETE, EnumSet.of(TypeVisite.MONUMENT, TypeVisite.MUSEE, TypeVisite.JARDIN, TypeVisite.CAFE),
            Thematique.HISTOIRE_PATRIMOINE, EnumSet.of(TypeVisite.MONUMENT, TypeVisite.MUSEE),
            Thematique.CULTURE_ARTISANAT, EnumSet.of(TypeVisite.MUSEE, TypeVisite.MONUMENT),
            Thematique.NATURE_RANDONNEE, EnumSet.of(TypeVisite.JARDIN),
            Thematique.SAFARI_CULINAIRE, EnumSet.of(TypeVisite.CAFE),
            Thematique.LUXE_SPA, EnumSet.of(TypeVisite.HOTEL),
            Thematique.DESERT_SAHARA, EnumSet.noneOf(TypeVisite.class)));

    /** Idées de demi-journées libres propres à une thématique, proposées en premier. */
    static final Map<Thematique, String> LIBRES_PAR_THEMATIQUE = new EnumMap<>(Map.of(
            Thematique.DESERT_SAHARA, "excursion vers le désert, à organiser auprès d'un partenaire",
            Thematique.CULTURE_ARTISANAT, "atelier d'artisanat (poterie, zellige, cuir), à réserver sur place",
            Thematique.SAFARI_CULINAIRE, "cours de cuisine marocaine, à réserver sur place",
            Thematique.LUXE_SPA, "hammam et soins dans un spa",
            Thematique.NATURE_RANDONNEE, "balade en plein air aux alentours de la ville"));

    static final List<String> LIBRES_GENERIQUES = List.of(
            "flânerie dans la médina et ses ruelles",
            "découverte des souks et de l'artisanat local",
            "promenade à votre rythme et pause dans un café",
            "temps de repos");

    public Voyage genererItineraire(CriteresVoyageRequest criteres) {
        List<Ville> villes = villesDuVoyage(criteres);
        Voyage voyage = new Voyage();
        voyage.setTitre(titre(villes, criteres.dureeJours()));
        voyage.setDureeJours(criteres.dureeJours());
        voyage.setDevise(criteres.devise());
        voyage.setStanding(criteres.standing());
        voyage.setCompagnons(criteres.compagnons());
        voyage.setThematiques(EnumSet.copyOf(criteres.thematiques()));
        voyage.setBudgetGlobal(criteres.budgetGlobal());
        voyage.setDateCreation(LocalDateTime.now(horloge));
        voyage.setDestinationPrincipale(villes.get(0));
        voyage.setEtapes(new LinkedHashSet<>(villes.subList(1, villes.size())));

        Set<TypeVisite> types = typesDeVisite(criteres.thematiques());
        Rotation libres = new Rotation(suggestionsLibres(criteres.thematiques()));
        Set<Long> utilises = new HashSet<>();
        int[] joursParVille = repartirJours(criteres.dureeJours(), villes.size());
        int numero = 1;
        for (int i = 0; i < villes.size(); i++) {
            Ville ville = villes.get(i);
            List<Lieu> lieux = lieuRepository.findByVilleIdOrderByIdAsc(ville.getId());
            Deque<Lieu> visites = fileDeVisites(lieux, types);
            Deque<Lieu> tables = fileDeRepas(lieux);
            Rotation plats = new Rotation(platRepository.findByVilleId(ville.getId()).stream().map(Plat::getNom).toList());
            for (int j = 0; j < joursParVille[i]; j++) {
                JourItineraire jour = new JourItineraire();
                jour.setNumeroJour(numero);
                jour.setTitre("Jour " + numero + " · " + ville.getNom());
                jour.setVille(ville);
                ajouter(jour, Creneau.MATIN, visite(visites, utilises, libres));
                ajouter(jour, Creneau.DEJEUNER, repas(tables, utilises, plats, "Déjeuner"));
                ajouter(jour, Creneau.APRES_MIDI, visite(visites, utilises, libres));
                ajouter(jour, Creneau.SOIR, repas(tables, utilises, plats, "Dîner"));
                voyage.ajouterJour(jour);
                numero++;
            }
        }
        return voyage;
    }

    /** Ville principale puis étapes, dans l'ordre ; refuse doublons, villes inconnues et excès d'étapes. */
    private List<Ville> villesDuVoyage(CriteresVoyageRequest criteres) {
        List<Long> ids = new ArrayList<>();
        ids.add(criteres.destinationPrincipaleId());
        ids.addAll(criteres.etapes());
        if (criteres.etapes().contains(criteres.destinationPrincipaleId())) {
            throw new RequeteInvalideException("La destination principale ne peut pas être aussi une étape.");
        }
        if (new HashSet<>(ids).size() != ids.size()) {
            throw new RequeteInvalideException("Une étape ne peut figurer qu'une fois.");
        }
        if (criteres.etapes().size() > criteres.dureeJours() - 1) {
            throw new RequeteInvalideException("Trop d'étapes pour la durée : au moins un jour par ville.");
        }
        Map<Long, Ville> trouvees = villeRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Ville::getId, Function.identity()));
        return ids.stream().map(id -> {
            Ville v = trouvees.get(id);
            if (v == null) {
                throw new RequeteInvalideException("Ville inconnue : " + id + ".");
            }
            return v;
        }).toList();
    }

    /** Durée répartie équitablement ; le reste de la division va à la destination principale. */
    static int[] repartirJours(int duree, int nombreVilles) {
        int[] jours = new int[nombreVilles];
        java.util.Arrays.fill(jours, duree / nombreVilles);
        jours[0] += duree % nombreVilles;
        return jours;
    }

    static Set<TypeVisite> typesDeVisite(Set<Thematique> thematiques) {
        Set<TypeVisite> types = EnumSet.noneOf(TypeVisite.class);
        thematiques.forEach(t -> types.addAll(VISITES_PAR_THEMATIQUE.get(t)));
        return types;
    }

    static List<String> suggestionsLibres(Set<Thematique> thematiques) {
        List<String> idees = new ArrayList<>();
        EnumSet.copyOf(thematiques).forEach(t -> {
            if (LIBRES_PAR_THEMATIQUE.containsKey(t)) {
                idees.add(LIBRES_PAR_THEMATIQUE.get(t));
            }
        });
        idees.addAll(LIBRES_GENERIQUES);
        return idees;
    }

    static TypeVisite typeDe(Lieu lieu) {
        if (lieu instanceof Monument) {
            return TypeVisite.MONUMENT;
        }
        if (lieu.getCategorie() == null) {
            return null;
        }
        return switch (lieu.getCategorie()) {
            case MUSEE -> TypeVisite.MUSEE;
            case JARDIN -> TypeVisite.JARDIN;
            case CAFE -> TypeVisite.CAFE;
            case HOTEL -> TypeVisite.HOTEL;
            // Mosquées : souvent réservées aux musulmans ; restaurants : créneaux repas.
            case MOSQUEE, RESTAURANT -> null;
        };
    }

    /** Lieux de visite retenus, en alternant les types (monument, musée, jardin...). */
    static Deque<Lieu> fileDeVisites(List<Lieu> lieux, Set<TypeVisite> types) {
        Map<TypeVisite, Deque<Lieu>> parType = new EnumMap<>(TypeVisite.class);
        for (Lieu l : lieux) {
            TypeVisite type = typeDe(l);
            if (type != null && types.contains(type)) {
                parType.computeIfAbsent(type, t -> new ArrayDeque<>()).add(l);
            }
        }
        Deque<Lieu> file = new ArrayDeque<>();
        while (parType.values().stream().anyMatch(d -> !d.isEmpty())) {
            parType.values().forEach(d -> {
                if (!d.isEmpty()) {
                    file.add(d.poll());
                }
            });
        }
        return file;
    }

    /** Tables pour les repas : restaurants d'abord, puis cafés. */
    static Deque<Lieu> fileDeRepas(List<Lieu> lieux) {
        Deque<Lieu> file = new ArrayDeque<>();
        lieux.stream().filter(l -> l.getCategorie() == CategorieLieu.RESTAURANT).forEach(file::add);
        lieux.stream().filter(l -> l.getCategorie() == CategorieLieu.CAFE).forEach(file::add);
        return file;
    }

    private static ActiviteProgrammee visite(Deque<Lieu> file, Set<Long> utilises, Rotation libres) {
        Lieu lieu = prochain(file, utilises);
        ActiviteProgrammee a = new ActiviteProgrammee();
        if (lieu != null) {
            a.setLieu(lieu);
            a.setDescription((interieurReserve(lieu) ? "Découverte de l'extérieur : " : typeDe(lieu).prefixe)
                    + lieu.getNom());
        } else {
            a.setDescription("Demi-journée libre : " + libres.suivant());
        }
        return a;
    }

    /** Monument dont l'intérieur est réservé aux musulmans (indiqué dans ses horaires). */
    static boolean interieurReserve(Lieu lieu) {
        return Horaires.accesReserve(lieu.getHoraires());
    }

    private static ActiviteProgrammee repas(Deque<Lieu> file, Set<Long> utilises, Rotation plats, String moment) {
        Lieu lieu = prochain(file, utilises);
        ActiviteProgrammee a = new ActiviteProgrammee();
        if (lieu != null) {
            a.setLieu(lieu);
            a.setDescription(moment + " : " + lieu.getNom());
        } else if (!plats.estVide()) {
            a.setDescription(moment + " libre : goûtez " + plats.suivant() + ", une spécialité locale");
        } else {
            a.setDescription(moment + " libre : cuisine locale dans la médina");
        }
        return a;
    }

    /** Prochain lieu jamais utilisé dans le voyage, ou null. */
    private static Lieu prochain(Deque<Lieu> file, Set<Long> utilises) {
        while (!file.isEmpty()) {
            Lieu l = file.poll();
            if (utilises.add(l.getId())) {
                return l;
            }
        }
        return null;
    }

    private static void ajouter(JourItineraire jour, Creneau creneau, ActiviteProgrammee activite) {
        activite.setOrdre(creneau.ordinal() + 1);
        activite.setCreneau(creneau.libelle());
        jour.ajouterActivite(activite);
    }

    static String titre(List<Ville> villes, int duree) {
        List<String> noms = villes.stream().map(Ville::getNom).toList();
        String lieux = noms.size() == 1 ? "Séjour à " + noms.get(0)
                : String.join(", ", noms.subList(0, noms.size() - 1)) + " et " + noms.get(noms.size() - 1);
        return lieux + " · " + duree + (duree > 1 ? " jours" : " jour");
    }

    /** Parcourt une liste en boucle (suggestions libres, plats) pour varier les propositions. */
    static final class Rotation {
        private final List<String> valeurs;
        private int index;

        Rotation(List<String> valeurs) {
            this.valeurs = valeurs;
        }

        boolean estVide() {
            return valeurs.isEmpty();
        }

        String suivant() {
            String v = valeurs.get(index % valeurs.size());
            index++;
            return v;
        }
    }
}
