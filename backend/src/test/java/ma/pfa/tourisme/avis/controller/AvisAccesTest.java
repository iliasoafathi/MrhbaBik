package ma.pfa.tourisme.avis.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import ma.pfa.tourisme.avis.dto.StatistiquesAvisDto;
import ma.pfa.tourisme.avis.service.AvisAdminService;
import java.util.Optional;
import ma.pfa.tourisme.avis.dto.AvisDto;
import ma.pfa.tourisme.avis.dto.AvisPublieDto;
import ma.pfa.tourisme.avis.dto.ResumeAvisDto;
import ma.pfa.tourisme.avis.entity.Sentiment;
import ma.pfa.tourisme.avis.service.AvisAutruiException;
import ma.pfa.tourisme.avis.service.AvisDejaPublieException;
import ma.pfa.tourisme.avis.service.AvisService;
import ma.pfa.tourisme.commun.securite.JwtService;
import ma.pfa.tourisme.commun.securite.SecurityConfig;
import ma.pfa.tourisme.commun.securite.UtilisateurDetailsService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Consultation publique ; écriture réservée au Voyageur, jamais à l'administrateur (EF-28 à EF-30). */
@WebMvcTest(AvisController.class)
@Import(SecurityConfig.class)
class AvisAccesTest {

    private static final String EMAIL = "claire@exemple.ma";
    private static final String CORPS = "{\"note\":5,\"texte\":\"  Un jardin magnifique  \"}";
    private static final AvisDto AVIS = new AvisDto(9L, "Claire M.", 5, "Un jardin magnifique",
            LocalDateTime.of(2026, 12, 26, 11, 0), null);

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private UtilisateurDetailsService utilisateurDetailsService;
    @MockitoBean
    private AvisService avisService;
    @MockitoBean
    private AvisAdminService avisAdminService;

    @Test
    void seulLAdministrateurConsulteTousLesAvisEtLesStatistiques() throws Exception {
        when(avisAdminService.consulterAvis(null, 0, 20)).thenReturn(new PageImpl<>(List.of()));
        when(avisAdminService.consulterStatistiquesAvis(7L, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)))
                .thenReturn(new StatistiquesAvisDto(Map.of(Sentiment.POSITIF, 3), 1, 4));
        String stats = "/api/admin/avis/statistiques?lieuId=7&debut=2026-12-01&fin=2026-12-31";

        for (String url : List.of("/api/admin/avis", stats, "/api/admin/avis/lieux")) {
            mvc.perform(get(url)).andExpect(status().isUnauthorized());
            mvc.perform(get(url).with(user(EMAIL).roles("VOYAGEUR"))).andExpect(status().isForbidden());
        }
        verifyNoInteractions(avisAdminService);

        mvc.perform(get("/api/admin/avis").with(user("admin").roles("ADMIN"))).andExpect(status().isOk());
        mvc.perform(get(stats).with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sentiments.POSITIF").value(3))
                .andExpect(jsonPath("$.total").value(4));
        mvc.perform(get("/api/admin/avis/lieux").with(user("admin").roles("ADMIN"))).andExpect(status().isOk());
        mvc.perform(delete("/api/admin/avis").with(user("admin").roles("ADMIN")))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void unVisiteurConsulteEtFiltreLesAvis() throws Exception {
        when(avisService.consulter(7L, Sentiment.POSITIF, 0, 10)).thenReturn(new PageImpl<>(List.of(AVIS)));
        when(avisService.resumer(7L)).thenReturn(new ResumeAvisDto(4.5, 2));

        mvc.perform(get("/api/lieux/7/avis?sentiment=POSITIF"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].auteur").value("Claire M."));
        mvc.perform(get("/api/lieux/7/avis/resume"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.noteMoyenne").value(4.5));
        mvc.perform(get("/api/lieux/7/avis?sentiment=JOYEUX")).andExpect(status().isBadRequest());
    }

    @Test
    void unVisiteurNePeutRienEcrire() throws Exception {
        mvc.perform(get("/api/lieux/7/avis/mien")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/lieux/7/avis").contentType(MediaType.APPLICATION_JSON).content(CORPS))
                .andExpect(status().isUnauthorized());
        mvc.perform(put("/api/avis/9").contentType(MediaType.APPLICATION_JSON).content(CORPS))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/avis/9")).andExpect(status().isUnauthorized());
        verifyNoInteractions(avisService);
    }

    @Test
    void unAdministrateurNePeutRienEcrire() throws Exception {
        mvc.perform(post("/api/lieux/7/avis").with(user("admin").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content(CORPS)).andExpect(status().isForbidden());
        mvc.perform(put("/api/avis/9").with(user("admin").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content(CORPS)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/avis/9").with(user("admin").roles("ADMIN"))).andExpect(status().isForbidden());
        verifyNoInteractions(avisService);
    }

    @Test
    void unVoyageurPublieUnAvisDebarrasseDesEspaces() throws Exception {
        when(avisService.publierAvis(EMAIL, 7L, "Un jardin magnifique", 5))
                .thenReturn(new AvisPublieDto(AVIS, new ResumeAvisDto(5.0, 1)));

        mvc.perform(post("/api/lieux/7/avis").with(user(EMAIL).roles("VOYAGEUR"))
                        .contentType(MediaType.APPLICATION_JSON).content(CORPS))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.avis.sentiment").isEmpty())
                .andExpect(jsonPath("$.resume.nombreAvis").value(1));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"note\":0,\"texte\":\"Un jardin magnifique\"}",
            "{\"note\":6,\"texte\":\"Un jardin magnifique\"}",
            "{\"texte\":\"Un jardin magnifique\"}",
            "{\"note\":5}",
            "{\"note\":5,\"texte\":\"court           \"}",
    })
    void unContenuInvalideEstRefuse(String corps) throws Exception {
        mvc.perform(post("/api/lieux/7/avis").with(user(EMAIL).roles("VOYAGEUR"))
                        .contentType(MediaType.APPLICATION_JSON).content(corps))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION"));
        verifyNoInteractions(avisService);
    }

    @Test
    void unTexteTropLongEstRefuse() throws Exception {
        mvc.perform(post("/api/lieux/7/avis").with(user(EMAIL).roles("VOYAGEUR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":5,\"texte\":\"" + "a".repeat(1001) + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void lesErreursMetierOntLeBonStatut() throws Exception {
        when(avisService.publierAvis(any(), anyLong(), any(), anyInt())).thenThrow(new AvisDejaPublieException());
        when(avisService.modifier(any(), anyLong(), any(), anyInt())).thenThrow(new AvisAutruiException());

        mvc.perform(post("/api/lieux/7/avis").with(user(EMAIL).roles("VOYAGEUR"))
                        .contentType(MediaType.APPLICATION_JSON).content(CORPS))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("AVIS_DEJA_PUBLIE"));
        mvc.perform(put("/api/avis/9").with(user(EMAIL).roles("VOYAGEUR"))
                        .contentType(MediaType.APPLICATION_JSON).content(CORPS))
                .andExpect(status().isForbidden());
    }

    @Test
    void monAvisEtSuppression() throws Exception {
        when(avisService.monAvis(EMAIL, 7L)).thenReturn(Optional.empty());

        mvc.perform(get("/api/lieux/7/avis/mien").with(user(EMAIL).roles("VOYAGEUR")))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/avis/9").with(user(EMAIL).roles("VOYAGEUR"))).andExpect(status().isNoContent());
        verify(avisService).supprimer(EMAIL, 9L);
    }
}
