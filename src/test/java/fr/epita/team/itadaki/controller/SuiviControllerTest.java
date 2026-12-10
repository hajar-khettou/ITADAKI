package fr.epita.team.itadaki.controller;

import fr.epita.team.itadaki.dto.BilanJourDto;
import fr.epita.team.itadaki.dto.JournalDto;
import fr.epita.team.itadaki.dto.StatistiquesDto;
import fr.epita.team.itadaki.service.RepasService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests de {@link SuiviController} : journal, calendrier et statistiques.
 * <p>
 * On vérifie surtout la lecture des paramètres (date, mois, nombre de jours) et
 * leurs valeurs par défaut.
 */
@WebMvcTest(SuiviController.class)
@DisplayName("SuiviController")
class SuiviControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RepasService repasService;

    /** Le journal d'un jour précis. */
    @Test
    @DisplayName("GET /api/journal?date=… : journal du jour demandé")
    void journalDuJour() throws Exception {
        LocalDate jour = LocalDate.of(2026, 12, 7);
        when(repasService.journal(jour)).thenReturn(new JournalDto(bilan(jour, 1850, 3), List.of()));

        mockMvc.perform(get("/api/journal").param("date", "2026-12-07"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bilan.date").value("2026-12-07"))
                .andExpect(jsonPath("$.bilan.calories").value(1850.0))
                .andExpect(jsonPath("$.bilan.nombreRepas").value(3));
    }

    /** Sans date, c'est le journal d'aujourd'hui. */
    @Test
    @DisplayName("GET /api/journal : aujourd'hui par défaut")
    void journalParDefaut() throws Exception {
        when(repasService.journal(any())).thenReturn(new JournalDto(bilan(LocalDate.now(), 0, 0), List.of()));

        mockMvc.perform(get("/api/journal")).andExpect(status().isOk());

        verify(repasService).journal(LocalDate.now());
    }

    /** Une date mal écrite est refusée. */
    @Test
    @DisplayName("GET /api/journal?date=… : date invalide → 400")
    void journalDateInvalide() throws Exception {
        mockMvc.perform(get("/api/journal").param("date", "07/12/2026"))
                .andExpect(status().isBadRequest());
    }

    /** Le calendrier d'un mois donné au format AAAA-MM. */
    @Test
    @DisplayName("GET /api/calendrier?mois=… : calendrier du mois demandé")
    void calendrier() throws Exception {
        when(repasService.calendrier(YearMonth.of(2026, 12)))
                .thenReturn(List.of(bilan(LocalDate.of(2026, 12, 1), 1200, 2)));

        mockMvc.perform(get("/api/calendrier").param("mois", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].date").value("2026-12-01"))
                .andExpect(jsonPath("$[0].calories").value(1200.0));
    }

    /** Sans mois, c'est le mois en cours. */
    @Test
    @DisplayName("GET /api/calendrier : mois en cours par défaut")
    void calendrierParDefaut() throws Exception {
        when(repasService.calendrier(any())).thenReturn(List.of());

        mockMvc.perform(get("/api/calendrier")).andExpect(status().isOk());

        verify(repasService).calendrier(YearMonth.now());
    }

    /** Les statistiques portent sur 7 jours par défaut. */
    @Test
    @DisplayName("GET /api/statistiques : 7 jours par défaut")
    void statistiquesParDefaut() throws Exception {
        when(repasService.statistiques(anyInt()))
                .thenReturn(new StatistiquesDto(List.of(), 1200, 120, 45, 50, 9, 3));

        mockMvc.perform(get("/api/statistiques"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moyenneCalories").value(1200.0))
                .andExpect(jsonPath("$.totalRepas").value(3));
        verify(repasService).statistiques(7);
    }

    /** Le nombre de jours peut être choisi. */
    @Test
    @DisplayName("GET /api/statistiques?jours=30 : période choisie")
    void statistiquesSur30Jours() throws Exception {
        when(repasService.statistiques(anyInt()))
                .thenReturn(new StatistiquesDto(List.of(), 0, 0, 0, 0, 0, 0));

        mockMvc.perform(get("/api/statistiques").param("jours", "30")).andExpect(status().isOk());

        verify(repasService).statistiques(30);
    }

    /**
     * Crée le bilan d'un jour.
     *
     * @param date        le jour
     * @param calories    les calories du jour
     * @param nombreRepas le nombre de repas
     * @return le bilan
     */
    private static BilanJourDto bilan(LocalDate date, double calories, int nombreRepas) {
        return new BilanJourDto(date, calories, 0, 0, 0, 0, nombreRepas);
    }
}
