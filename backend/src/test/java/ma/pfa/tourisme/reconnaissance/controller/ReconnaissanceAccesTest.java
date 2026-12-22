package ma.pfa.tourisme.reconnaissance.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import ma.pfa.tourisme.commun.securite.JwtService;
import ma.pfa.tourisme.commun.securite.SecurityConfig;
import ma.pfa.tourisme.commun.securite.UtilisateurDetailsService;
import ma.pfa.tourisme.exploration.controller.MonumentController;
import ma.pfa.tourisme.exploration.service.MonumentService;
import ma.pfa.tourisme.reconnaissance.dto.ReconnaissanceDto;
import ma.pfa.tourisme.reconnaissance.dto.StatutReconnaissance;
import ma.pfa.tourisme.reconnaissance.service.ReconnaissanceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;

/** Scanner, recherche manuelle et fiche : ouverts au visiteur (EF-25 à EF-27). */
@WebMvcTest({ReconnaissanceController.class, MonumentController.class})
@Import(SecurityConfig.class)
class ReconnaissanceAccesTest {

    private static final byte[] CONTENU = {1, 2, 3};
    private static final MockMultipartFile IMAGE = new MockMultipartFile("image", "p.jpg", "image/jpeg", CONTENU);

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private UtilisateurDetailsService utilisateurDetailsService;
    @MockitoBean
    private ReconnaissanceService reconnaissanceService;
    @MockitoBean
    private MonumentService monumentService;

    @Test
    void unVisiteurScanneSansCompte() throws Exception {
        when(reconnaissanceService.reconnaitre(CONTENU, 34.02, -6.82, null, null))
                .thenReturn(new ReconnaissanceDto(StatutReconnaissance.SERVICE_INDISPONIBLE, null, null, List.of()));

        mvc.perform(multipart("/api/reconnaissances").file(IMAGE).param("latitude", "34.02").param("longitude", "-6.82"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("SERVICE_INDISPONIBLE"));
    }

    @Test
    void leCompteDuVoyageurEstTransmis() throws Exception {
        mvc.perform(multipart("/api/reconnaissances").file(IMAGE).param("villeId", "5")
                        .with(user("claire@exemple.ma").roles("VOYAGEUR")))
                .andExpect(status().isOk());

        verify(reconnaissanceService).reconnaitre(CONTENU, null, null, 5L, "claire@exemple.ma");
    }

    @Test
    void laPhotoEstObligatoire() throws Exception {
        mvc.perform(multipart("/api/reconnaissances").param("villeId", "5")).andExpect(status().isBadRequest());
        verifyNoInteractions(reconnaissanceService);
    }

    @Test
    void unePhotoTropLourdeDonneUnMessageClair() throws Exception {
        when(reconnaissanceService.reconnaitre(any(), any(), any(), any(), any()))
                .thenThrow(new MaxUploadSizeExceededException(5_242_880));

        mvc.perform(multipart("/api/reconnaissances").file(IMAGE).param("villeId", "5"))
                .andExpect(status().is(413))
                .andExpect(jsonPath("$.message").value("La photo dépasse 5 Mo."));
    }

    @Test
    void unEnvoiMalFormeEstUneErreurDuClient() throws Exception {
        when(reconnaissanceService.reconnaitre(any(), any(), any(), any(), any()))
                .thenThrow(new MultipartException("flux coupé"));

        mvc.perform(multipart("/api/reconnaissances").file(IMAGE).param("villeId", "5"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void laRechercheManuelleEtLaFicheSontPubliques() throws Exception {
        mvc.perform(get("/api/monuments?villeId=1")).andExpect(status().isOk());
        mvc.perform(get("/api/monuments/10")).andExpect(status().isOk());
        verify(monumentService).getFicheMonument(10L);
    }
}
