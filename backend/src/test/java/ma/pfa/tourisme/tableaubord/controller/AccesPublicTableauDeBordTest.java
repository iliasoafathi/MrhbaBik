package ma.pfa.tourisme.tableaubord.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import ma.pfa.tourisme.commun.securite.JwtService;
import ma.pfa.tourisme.commun.securite.SecurityConfig;
import ma.pfa.tourisme.commun.securite.UtilisateurDetailsService;
import ma.pfa.tourisme.tableaubord.dto.MeteoDto;
import ma.pfa.tourisme.tableaubord.dto.TableauDeBordDto;
import ma.pfa.tourisme.exploration.dto.VilleDto;
import ma.pfa.tourisme.tableaubord.service.EvenementService;
import ma.pfa.tourisme.tableaubord.service.NumeroUrgenceService;
import ma.pfa.tourisme.tableaubord.service.ServiceVoyageurService;
import ma.pfa.tourisme.tableaubord.service.TableauDeBordService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Les consultations du tableau de bord (M1) sont accessibles aux visiteurs, sans jeton. */
@WebMvcTest({TableauDeBordController.class, ServiceVoyageurController.class,
        NumeroUrgenceController.class, EvenementController.class})
@Import(SecurityConfig.class)
class AccesPublicTableauDeBordTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private UtilisateurDetailsService utilisateurDetailsService;
    @MockitoBean
    private TableauDeBordService tableauDeBordService;
    @MockitoBean
    private ServiceVoyageurService serviceVoyageurService;
    @MockitoBean
    private NumeroUrgenceService numeroUrgenceService;
    @MockitoBean
    private EvenementService evenementService;

    @Test
    void unVisiteurConsulteLeTableauDeBord() throws Exception {
        when(tableauDeBordService.consulter(null, null)).thenReturn(new TableauDeBordDto(
                new VilleDto(1L, "Marrakech", "Marrakech-Safi", 31.6295, -7.9811), null, true, MeteoDto.indisponible(), "r", List.of()));

        mvc.perform(get("/api/tableau-de-bord"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ville.nom").value("Marrakech"))
                .andExpect(jsonPath("$.meteo.source").value(MeteoDto.SOURCE));
    }

    @Test
    void unVisiteurConsulteServicesUrgencesEtEvenements() throws Exception {
        when(serviceVoyageurService.lister(null)).thenReturn(List.of());
        when(numeroUrgenceService.lister(null)).thenReturn(List.of());
        when(evenementService.listerAVenir(any(), anyInt(), anyInt())).thenReturn(Page.empty());

        mvc.perform(get("/api/services-voyageurs")).andExpect(status().isOk());
        mvc.perform(get("/api/numeros-urgence")).andExpect(status().isOk());
        mvc.perform(get("/api/evenements")).andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(0));
    }

    @Test
    void unParametreMalTypeRenvoie400() throws Exception {
        mvc.perform(get("/api/services-voyageurs").param("type", "INCONNU"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("REQUETE_INVALIDE"));
    }

    @Test
    void lesEcrituresRestentProtegees() throws Exception {
        mvc.perform(post("/api/evenements")).andExpect(status().isUnauthorized());
    }
}
