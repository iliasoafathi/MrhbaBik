package ma.pfa.tourisme.admin.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import ma.pfa.tourisme.admin.dto.PlatAdminDto;
import ma.pfa.tourisme.admin.dto.PlatAdminRequest;
import ma.pfa.tourisme.admin.service.ActiviteAdminService;
import ma.pfa.tourisme.admin.service.EvenementAdminService;
import ma.pfa.tourisme.admin.service.LieuAdminService;
import ma.pfa.tourisme.admin.service.MonumentAdminService;
import ma.pfa.tourisme.admin.service.NumeroUrgenceAdminService;
import ma.pfa.tourisme.admin.service.PlatAdminService;
import ma.pfa.tourisme.commun.securite.JwtService;
import ma.pfa.tourisme.commun.securite.SecurityConfig;
import ma.pfa.tourisme.commun.securite.UtilisateurDetailsService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Gestion du contenu réservée à l'administrateur (EF-31). */
@WebMvcTest({LieuAdminController.class, MonumentAdminController.class, ActiviteAdminController.class,
        EvenementAdminController.class, NumeroUrgenceAdminController.class, PlatAdminController.class,
        PartenaireAdminController.class})
@Import(SecurityConfig.class)
class AdminAccesTest {

    private static final String PLAT = "{\"nom\":\" Tanjia \",\"villeId\":1}";
    private static final PlatAdminDto TANJIA = new PlatAdminDto(3L, "Tanjia", null, null, 1L, "Marrakech");

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private UtilisateurDetailsService utilisateurDetailsService;
    @MockitoBean
    private LieuAdminService lieuService;
    @MockitoBean
    private MonumentAdminService monumentService;
    @MockitoBean
    private ActiviteAdminService activiteService;
    @MockitoBean
    private EvenementAdminService evenementService;
    @MockitoBean
    private NumeroUrgenceAdminService numeroService;
    @MockitoBean
    private PlatAdminService platService;

    @ParameterizedTest
    @ValueSource(strings = {"lieux", "monuments", "activites", "evenements", "numeros-urgence", "plats",
            "partenaires"})
    void seulLAdministrateurYAccede(String ressource) throws Exception {
        String url = "/api/admin/" + ressource;
        mvc.perform(get(url)).andExpect(status().isUnauthorized());
        mvc.perform(get(url).with(user("claire").roles("VOYAGEUR"))).andExpect(status().isForbidden());
        mvc.perform(delete(url + "/1").with(user("claire").roles("VOYAGEUR"))).andExpect(status().isForbidden());
        verifyNoInteractions(lieuService, monumentService, activiteService, evenementService, numeroService,
                platService);

        mvc.perform(get(url).with(user("admin").roles("ADMIN"))).andExpect(status().isOk());
    }

    @Test
    void lAdministrateurGereUnPlat() throws Exception {
        PlatAdminRequest attendue = new PlatAdminRequest("Tanjia", null, null, 1L);
        when(platService.lister("tan", 1L, 0, 20)).thenReturn(new PageImpl<>(List.of(TANJIA)));
        when(platService.creer(attendue)).thenReturn(TANJIA);
        when(platService.modifier(3L, attendue)).thenReturn(TANJIA);

        mvc.perform(get("/api/admin/plats?recherche=tan&villeId=1").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].nom").value("Tanjia"));
        mvc.perform(post("/api/admin/plats").with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(PLAT))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(3));
        mvc.perform(put("/api/admin/plats/3").with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(PLAT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3));
        mvc.perform(delete("/api/admin/plats/3").with(user("admin").roles("ADMIN")))
                .andExpect(status().isNoContent());
        verify(platService).supprimer(3L);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "plats|{\"nom\":\"  \",\"villeId\":1}",
            "lieux|{\"nom\":\"Café\",\"categorie\":\"CAFE\",\"latitude\":91,\"longitude\":0,\"villeId\":1}",
            "monuments|{\"nom\":\"M\",\"latitude\":0,\"longitude\":0,\"villeId\":1,\"codeApiVision\":\"a b\"}",
            "activites|{\"titre\":\"A\",\"type\":\"LOISIR\",\"prix\":10,\"devise\":\"MAD\","
                    + "\"lienReservation\":\"javascript:alert(1)\",\"villeId\":1,\"partenaireId\":1}",
            "evenements|{\"titre\":\"Festival\"}",
            "numeros-urgence|{\"service\":\"Police\",\"numero\":\"abc\"}",
    })
    void uneSaisieInvalideEstRefusee(String ressource, String corps) throws Exception {
        mvc.perform(post("/api/admin/" + ressource).with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(corps))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION"));
        verifyNoInteractions(lieuService, monumentService, activiteService, evenementService, numeroService,
                platService);
    }

    @Test
    void creeUnEvenement() throws Exception {
        mvc.perform(post("/api/admin/evenements").with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titre\":\"Festival\",\"dateDebut\":\"2027-01-10\"}"))
                .andExpect(status().isCreated());
        verify(evenementService).creer(any());
    }
}
