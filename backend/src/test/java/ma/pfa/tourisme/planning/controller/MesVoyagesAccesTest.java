package ma.pfa.tourisme.planning.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import ma.pfa.tourisme.commun.entity.Devise;
import ma.pfa.tourisme.commun.erreur.RessourceIntrouvableException;
import ma.pfa.tourisme.commun.securite.JwtService;
import ma.pfa.tourisme.commun.securite.SecurityConfig;
import ma.pfa.tourisme.commun.securite.UtilisateurDetailsService;
import ma.pfa.tourisme.exploration.dto.VilleDto;
import ma.pfa.tourisme.planning.dto.BudgetDto;
import ma.pfa.tourisme.planning.dto.PartageDto;
import ma.pfa.tourisme.planning.dto.VoyageGenereDto;
import ma.pfa.tourisme.planning.dto.VoyageResumeDto;
import ma.pfa.tourisme.planning.dto.VoyageSauvegardeDto;
import ma.pfa.tourisme.planning.entity.Standing;
import ma.pfa.tourisme.planning.entity.Thematique;
import ma.pfa.tourisme.planning.entity.TypeCompagnon;
import ma.pfa.tourisme.planning.service.PlanningService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Mes voyages (EF-18, EF-19) : réservé au Voyageur connecté, sauf le lien de partage public. */
@WebMvcTest(PlanningController.class)
@Import(SecurityConfig.class)
class MesVoyagesAccesTest {

    private static final String EMAIL = "claire@exemple.ma";
    private static final String CRITERES = """
            {"destinationPrincipaleId":1,"etapeIds":[],"dureeJours":3,"devise":"MAD","standing":"STANDARD",
             "compagnons":"COUPLE","thematiques":["HISTOIRE_PATRIMOINE"],"budgetGlobal":3000}
            """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private UtilisateurDetailsService utilisateurDetailsService;
    @MockitoBean
    private PlanningService planningService;

    private static RequestPostProcessor voyageur() {
        return user(EMAIL).roles("VOYAGEUR");
    }

    private static VoyageGenereDto programme() {
        return new VoyageGenereDto("Séjour", 3, Devise.MAD, Standing.STANDARD, TypeCompagnon.COUPLE,
                Set.of(Thematique.HISTOIRE_PATRIMOINE), new VilleDto(1L, "Marrakech", null, 31.6295, -7.9811), List.of(),
                new BudgetDto(Devise.MAD, 3000, 1000, List.of()), List.of(), List.of());
    }

    @Test
    void unVisiteurNePeutNiSauvegarderNiConsulterNiSupprimer() throws Exception {
        mvc.perform(post("/api/voyages").contentType(MediaType.APPLICATION_JSON).content(CRITERES))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/voyages")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/voyages/10")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/voyages/10/partage")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/voyages/10")).andExpect(status().isUnauthorized());
        verifyNoInteractions(planningService);
    }

    @Test
    void unAdministrateurNeSauvegardePasDeVoyage() throws Exception {
        mvc.perform(post("/api/voyages").with(user("admin@exemple.ma").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(CRITERES))
                .andExpect(status().isForbidden());
        verifyNoInteractions(planningService);
    }

    @Test
    void unVoyageurSauvegardeUnVoyagePourSonCompte() throws Exception {
        when(planningService.sauvegarder(eq(EMAIL), any()))
                .thenReturn(new VoyageSauvegardeDto(10L, LocalDateTime.now(), false, null, programme()));

        mvc.perform(post("/api/voyages").with(voyageur()).contentType(MediaType.APPLICATION_JSON).content(CRITERES))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.programme.titre").value("Séjour"));
    }

    @Test
    void desCriteresInvalidesNeSontPasSauvegardes() throws Exception {
        mvc.perform(post("/api/voyages").with(voyageur()).contentType(MediaType.APPLICATION_JSON)
                        .content(CRITERES.replace("\"dureeJours\":3", "\"dureeJours\":15")))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(planningService);
    }

    @Test
    void unVoyageurListeSesVoyages() throws Exception {
        when(planningService.mesVoyages(eq(EMAIL), any())).thenReturn(new PageImpl<>(List.of(new VoyageResumeDto(
                10L, "Séjour", 3, new VilleDto(1L, "Marrakech", null, 31.6295, -7.9811), 3000, Devise.MAD, LocalDateTime.now(), false))));

        mvc.perform(get("/api/voyages").with(voyageur()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].titre").value("Séjour"));
    }

    @Test
    void leVoyageDUnAutreVoyageurRenvoie404() throws Exception {
        when(planningService.consulter(EMAIL, 99L)).thenThrow(new RessourceIntrouvableException("Voyage introuvable."));

        mvc.perform(get("/api/voyages/99").with(voyageur()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESSOURCE_INTROUVABLE"));
    }

    @Test
    void unVoyageurPartageEtSupprimeSonVoyage() throws Exception {
        when(planningService.partager(EMAIL, 10L)).thenReturn(new PartageDto("abc"));

        mvc.perform(post("/api/voyages/10/partage").with(voyageur()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lienPartage").value("abc"));
        mvc.perform(delete("/api/voyages/10").with(voyageur())).andExpect(status().isNoContent());
        verify(planningService).supprimer(EMAIL, 10L);
    }

    @Test
    void unVisiteurOuvreUnLienDePartageEnLectureSeule() throws Exception {
        when(planningService.consulterPartage("abc")).thenReturn(programme());

        mvc.perform(get("/api/voyages/partages/abc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titre").value("Séjour"))
                .andExpect(jsonPath("$.id").doesNotExist());
        mvc.perform(delete("/api/voyages/partages/abc")).andExpect(status().isUnauthorized());
    }
}
