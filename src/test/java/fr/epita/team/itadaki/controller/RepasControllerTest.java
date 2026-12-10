package fr.epita.team.itadaki.controller;

import fr.epita.team.itadaki.dto.CorrectionRequest;
import fr.epita.team.itadaki.dto.RepasDto;
import fr.epita.team.itadaki.exception.AnalyseImpossibleException;
import fr.epita.team.itadaki.exception.PhotoInvalideException;
import fr.epita.team.itadaki.exception.RepasIntrouvableException;
import fr.epita.team.itadaki.model.Appreciation;
import fr.epita.team.itadaki.model.Moment;
import fr.epita.team.itadaki.model.Photo;
import fr.epita.team.itadaki.service.RepasService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests de {@link RepasController} et de la gestion des erreurs
 * ({@code GestionnaireErreurs}).
 * <p>
 * {@code @WebMvcTest} ne démarre que la couche web : les requêtes HTTP sont simulées
 * avec {@link MockMvc} et le service est un mock. On vérifie les routes, les codes
 * HTTP, la validation des données et le format des erreurs ({@code ProblemDetail}).
 */
@WebMvcTest(RepasController.class)
@DisplayName("RepasController")
class RepasControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RepasService repasService;

    /** Analyser une photo répond 201 Created avec le repas. */
    @Test
    @DisplayName("POST /api/repas : analyse la photo et répond 201")
    void analyser() throws Exception {
        MockMultipartFile photo = new MockMultipartFile("photo", "plat.jpg", "image/jpeg", new byte[]{1, 2, 3});
        when(repasService.analyserPhoto(any(), eq(Moment.DEJEUNER))).thenReturn(repas(7L, "Couscous royal"));

        mockMvc.perform(multipart("/api/repas").file(photo).param("moment", "DEJEUNER"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.nomPlat").value("Couscous royal"))
                .andExpect(jsonPath("$.photoUrl").value("/api/repas/7/photo"))
                .andExpect(jsonPath("$.calories").value(850.0));
    }

    /** Une photo invalide donne 400 avec un ProblemDetail. */
    @Test
    @DisplayName("POST /api/repas : photo invalide → 400")
    void photoInvalide() throws Exception {
        MockMultipartFile texte = new MockMultipartFile("photo", "notes.txt", "text/plain", "x".getBytes());
        when(repasService.analyserPhoto(any(), any()))
                .thenThrow(new PhotoInvalideException("Le fichier envoyé n'est pas une image."));

        mockMvc.perform(multipart("/api/repas").file(texte))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Photo invalide"))
                .andExpect(jsonPath("$.detail").value("Le fichier envoyé n'est pas une image."));
    }

    /** Une photo sans plat donne 422 Unprocessable Content. */
    @Test
    @DisplayName("POST /api/repas : pas de plat sur la photo → 422")
    void pasDePlat() throws Exception {
        MockMultipartFile photo = new MockMultipartFile("photo", "chat.jpg", "image/jpeg", new byte[]{1});
        when(repasService.analyserPhoto(any(), any()))
                .thenThrow(new AnalyseImpossibleException("Je ne vois pas de plat sur cette photo."));

        mockMvc.perform(multipart("/api/repas").file(photo))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.title").value("Analyse impossible"));
    }

    /** Un repas inconnu donne 404 avec un ProblemDetail. */
    @Test
    @DisplayName("GET /api/repas/{id} : repas inconnu → 404")
    void repasIntrouvable() throws Exception {
        when(repasService.trouver(99L)).thenThrow(new RepasIntrouvableException(99L));

        mockMvc.perform(get("/api/repas/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Repas introuvable"))
                .andExpect(jsonPath("$.detail").value("Aucun repas avec l'identifiant 99"));
    }

    /** L'historique renvoie la liste des repas. */
    @Test
    @DisplayName("GET /api/repas : renvoie l'historique")
    void historique() throws Exception {
        when(repasService.historique()).thenReturn(List.of(repas(2L, "Dîner"), repas(1L, "Déjeuner")));

        mockMvc.perform(get("/api/repas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].nomPlat").value("Dîner"));
    }

    /** La photo est renvoyée avec son type et un cache de 30 jours. */
    @Test
    @DisplayName("GET /api/repas/{id}/photo : renvoie l'image avec son type")
    void photo() throws Exception {
        when(repasService.photo(3L)).thenReturn(new Photo(1L, new byte[]{4, 5, 6}, "image/jpeg"));

        mockMvc.perform(get("/api/repas/3/photo"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(content().bytes(new byte[]{4, 5, 6}))
                .andExpect(header().string("Cache-Control", "max-age=2592000"));
    }

    /** Une correction valide est transmise au service. */
    @Test
    @DisplayName("PUT /api/repas/{id} : corrige un repas")
    void corriger() throws Exception {
        when(repasService.corriger(eq(5L), any())).thenReturn(repas(5L, "Couscous royal"));

        mockMvc.perform(put("/api/repas/5").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nomPlat": "Couscous royal", "moment": "DEJEUNER", "calories": 850,
                         "glucides": 90, "lipides": 30, "proteines": 45, "fibres": 8}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nomPlat").value("Couscous royal"));
        verify(repasService).corriger(5L,
                new CorrectionRequest("Couscous royal", Moment.DEJEUNER, 850.0, 90.0, 30.0, 45.0, 8.0));
    }

    /** Des données invalides sont refusées (400) avant d'arriver au service. */
    @Test
    @DisplayName("PUT /api/repas/{id} : données invalides → 400, le service n'est pas appelé")
    void correctionInvalide() throws Exception {
        mockMvc.perform(put("/api/repas/5").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nomPlat": "", "calories": -10, "glucides": 0, "lipides": 0, "proteines": 0}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Données invalides"))
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.allOf(
                        org.hamcrest.Matchers.containsString("nomPlat"),
                        org.hamcrest.Matchers.containsString("calories"),
                        org.hamcrest.Matchers.containsString("fibres"))));
        verifyNoInteractions(repasService);
    }

    /** Un JSON mal formé donne 400. */
    @Test
    @DisplayName("PUT /api/repas/{id} : JSON mal formé → 400")
    void jsonMalForme() throws Exception {
        mockMvc.perform(put("/api/repas/5").contentType(MediaType.APPLICATION_JSON).content("{\"nomPlat\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Le corps de la requête est incomplet ou mal formé."));
        verifyNoInteractions(repasService);
    }

    /** La réanalyse transmet l'indication au service. */
    @Test
    @DisplayName("POST /api/repas/{id}/reanalyse : relance l'analyse avec l'indication")
    void reanalyser() throws Exception {
        when(repasService.reanalyser(4L, "c'est un couscous")).thenReturn(repas(4L, "Couscous"));

        mockMvc.perform(post("/api/repas/4/reanalyse").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"indications\": \"c'est un couscous\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nomPlat").value("Couscous"));
    }

    /** Une indication vide est refusée. */
    @Test
    @DisplayName("POST /api/repas/{id}/reanalyse : indication vide → 400")
    void reanalyseSansIndication() throws Exception {
        mockMvc.perform(post("/api/repas/4/reanalyse").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"indications\": \"   \"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(repasService);
    }

    /** Le moment peut être changé avec PATCH. */
    @Test
    @DisplayName("PATCH /api/repas/{id}/moment : change le moment")
    void changerMoment() throws Exception {
        when(repasService.changerMoment(3L, Moment.DINER)).thenReturn(repas(3L, "Soupe"));

        mockMvc.perform(patch("/api/repas/3/moment").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"moment\": \"DINER\"}"))
                .andExpect(status().isOk());
        verify(repasService).changerMoment(3L, Moment.DINER);
    }

    /** Un moment inconnu est refusé. */
    @Test
    @DisplayName("PATCH /api/repas/{id}/moment : moment inconnu → 400")
    void momentInconnu() throws Exception {
        mockMvc.perform(patch("/api/repas/3/moment").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"moment\": \"GOUTER\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(repasService);
    }

    /** Supprimer répond 204 No Content. */
    @Test
    @DisplayName("DELETE /api/repas/{id} : supprime et répond 204")
    void supprimer() throws Exception {
        mockMvc.perform(delete("/api/repas/6"))
                .andExpect(status().isNoContent());
        verify(repasService).supprimer(6L);
    }

    /** Supprimer un repas inconnu répond 404. */
    @Test
    @DisplayName("DELETE /api/repas/{id} : repas inconnu → 404")
    void supprimerInconnu() throws Exception {
        doThrow(new RepasIntrouvableException(42L)).when(repasService).supprimer(anyLong());

        mockMvc.perform(delete("/api/repas/42"))
                .andExpect(status().isNotFound());
    }

    /**
     * Crée un repas tel que le service le renverrait.
     *
     * @param id  son identifiant
     * @param nom le nom du plat
     * @return le DTO
     */
    private static RepasDto repas(Long id, String nom) {
        return new RepasDto(id, nom, Moment.DEJEUNER, LocalDateTime.of(2026, 12, 9, 12, 30),
                "/api/repas/" + id + "/photo", 850, 90, 30, 45, 8, Appreciation.BON,
                "Description", "Conseil", false, List.of(), List.of());
    }
}
