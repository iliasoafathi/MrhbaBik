package ma.pfa.tourisme.admin.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import ma.pfa.tourisme.admin.service.GestionContenu;
import ma.pfa.tourisme.commun.config.OpenApiConfig;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Endpoints communs de gestion du contenu (EF-31), réservés à l'administrateur. */
@SecurityRequirement(name = OpenApiConfig.BEARER)
public abstract class GestionContenuController<R, D> {

    private final GestionContenu<?, R, D> gestion;

    protected GestionContenuController(GestionContenu<?, R, D> gestion) {
        this.gestion = gestion;
    }

    @Operation(summary = "Lister le contenu, filtrable par texte et par ville (EF-31)")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public Page<D> lister(@RequestParam(required = false) String recherche,
                          @RequestParam(required = false) Long villeId,
                          @RequestParam(defaultValue = "0") int page,
                          @RequestParam(defaultValue = "20") int taille) {
        return gestion.lister(recherche, villeId, page, taille);
    }

    @Operation(summary = "Consulter un élément du contenu (EF-31)")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{id}")
    public D consulter(@PathVariable Long id) {
        return gestion.consulter(id);
    }

    @Operation(summary = "Créer un élément du contenu (EF-31)")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public D creer(@Valid @RequestBody R requete) {
        return gestion.creer(requete);
    }

    @Operation(summary = "Modifier un élément du contenu (EF-31)")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public D modifier(@PathVariable Long id, @Valid @RequestBody R requete) {
        return gestion.modifier(id, requete);
    }

    @Operation(summary = "Supprimer un élément du contenu (EF-31)")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        gestion.supprimer(id);
    }
}
