package ma.pfa.tourisme.exploration.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import ma.pfa.tourisme.commun.entity.Devise;
import ma.pfa.tourisme.commun.securite.JwtService;
import ma.pfa.tourisme.commun.securite.SecurityConfig;
import ma.pfa.tourisme.commun.securite.UtilisateurDetailsService;
import ma.pfa.tourisme.exploration.dto.ActiviteDto;
import ma.pfa.tourisme.exploration.entity.TypeActivite;
import ma.pfa.tourisme.exploration.service.ActiviteService;
import ma.pfa.tourisme.exploration.service.FavoriService;
import ma.pfa.tourisme.exploration.service.LieuService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Lieux et activités : consultation publique. Favoris : Voyageur connecté uniquement (EF-20 à EF-24). */
@WebMvcTest({LieuController.class, ActiviteController.class, FavoriController.class})
@Import(SecurityConfig.class)
class ExplorationAccesTest {

    private static final String EMAIL = "claire@exemple.ma";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private UtilisateurDetailsService utilisateurDetailsService;
    @MockitoBean
    private LieuService lieuService;
    @MockitoBean
    private ActiviteService activiteService;
    @MockitoBean
    private FavoriService favoriService;

    @Test
    void unVisiteurConsulteLesLieuxAProximite() throws Exception {
        when(lieuService.aProximite(eq(31.6), eq(-8.0), isNull(), eq(5000), eq("MUSEE"), eq(0), eq(20)))
                .thenReturn(new PageImpl<>(List.of()));

        mvc.perform(get("/api/lieux/proximite?latitude=31.6&longitude=-8.0&rayon=5000&categorie=MUSEE"))
                .andExpect(status().isOk());
        verify(lieuService).aProximite(31.6, -8.0, null, 5000, "MUSEE", 0, 20);
    }

    @Test
    void unVisiteurConsulteLeCatalogueEtUneActivite() throws Exception {
        when(activiteService.rechercher(any(), any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(new PageImpl<>(List.of()));
        when(activiteService.consulter(3L)).thenReturn(new ActiviteDto(3L, "Visite", TypeActivite.VISITE_GUIDEE,
                null, 350, Devise.MAD, 1L, "Marrakech", "KKday", "https://www.kkday.com"));

        mvc.perform(get("/api/activites?type=LOISIR&prixMax=500")).andExpect(status().isOk());
        mvc.perform(get("/api/activites/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lienReservation").value("https://www.kkday.com"));
    }

    @Test
    void unTypeDActiviteInconnuEstRefuse() throws Exception {
        mvc.perform(get("/api/activites?type=PLONGEE")).andExpect(status().isBadRequest());
        verifyNoInteractions(activiteService);
    }

    @Test
    void lesFavorisExigentUneConnexion() throws Exception {
        mvc.perform(get("/api/favoris")).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/favoris/1")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/favoris/1")).andExpect(status().isUnauthorized());
        verifyNoInteractions(favoriService);
    }

    @Test
    void unAdministrateurNAPasDeFavoris() throws Exception {
        mvc.perform(get("/api/favoris").with(user("admin@exemple.ma").roles("ADMIN")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(favoriService);
    }

    @Test
    void unVoyageurGereSesFavoris() throws Exception {
        when(favoriService.mesFavoris(EMAIL)).thenReturn(List.of());

        mvc.perform(get("/api/favoris").with(user(EMAIL).roles("VOYAGEUR"))).andExpect(status().isOk());
        mvc.perform(put("/api/favoris/1").with(user(EMAIL).roles("VOYAGEUR"))).andExpect(status().isOk());
        mvc.perform(delete("/api/favoris/1").with(user(EMAIL).roles("VOYAGEUR"))).andExpect(status().isNoContent());

        verify(favoriService).ajouter(EMAIL, 1L);
        verify(favoriService).retirer(EMAIL, 1L);
    }
}
