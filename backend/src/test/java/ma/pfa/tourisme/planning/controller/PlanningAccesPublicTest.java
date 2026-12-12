package ma.pfa.tourisme.planning.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Set;
import ma.pfa.tourisme.commun.entity.Devise;
import ma.pfa.tourisme.commun.securite.JwtService;
import ma.pfa.tourisme.commun.securite.SecurityConfig;
import ma.pfa.tourisme.commun.securite.UtilisateurDetailsService;
import ma.pfa.tourisme.exploration.dto.VilleDto;
import ma.pfa.tourisme.planning.dto.BudgetDto;
import ma.pfa.tourisme.planning.dto.VoyageGenereDto;
import ma.pfa.tourisme.planning.entity.Standing;
import ma.pfa.tourisme.planning.entity.Thematique;
import ma.pfa.tourisme.planning.entity.TypeCompagnon;
import ma.pfa.tourisme.planning.service.PlanningService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Un visiteur (sans jeton) peut générer un itinéraire ; les critères sont validés. */
@WebMvcTest(PlanningController.class)
@Import(SecurityConfig.class)
class PlanningAccesPublicTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private UtilisateurDetailsService utilisateurDetailsService;
    @MockitoBean
    private PlanningService planningService;

    private static final String CRITERES = """
            {"destinationPrincipaleId":1,"etapeIds":[2],"dureeJours":%d,"devise":"MAD","standing":"STANDARD",
             "compagnons":"COUPLE","thematiques":%s,"budgetGlobal":%s}
            """;

    @Test
    void unVisiteurGenereUnItineraire() throws Exception {
        when(planningService.generer(any())).thenReturn(new VoyageGenereDto("Séjour", 3, Devise.MAD, Standing.STANDARD,
                TypeCompagnon.COUPLE, Set.of(Thematique.HISTOIRE_PATRIMOINE), new VilleDto(1L, "Marrakech", null, 31.6295, -7.9811),
                List.of(), new BudgetDto(Devise.MAD, 3000, 1000, List.of()), List.of(), List.of()));

        mvc.perform(post("/api/voyages/generer").contentType(MediaType.APPLICATION_JSON)
                        .content(CRITERES.formatted(3, "[\"HISTOIRE_PATRIMOINE\"]", "3000")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.budget.budgetJournalier").value(1000));
    }

    @Test
    void desCriteresInvalidesSontRefuses() throws Exception {
        mvc.perform(post("/api/voyages/generer").contentType(MediaType.APPLICATION_JSON)
                        .content(CRITERES.formatted(15, "[]", "0")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION"));
        verifyNoInteractions(planningService);
    }
}
