package fr.epita.team.itadaki.controller;

import fr.epita.team.itadaki.dto.BilanJourDto;
import fr.epita.team.itadaki.dto.JournalDto;
import fr.epita.team.itadaki.dto.StatistiquesDto;
import fr.epita.team.itadaki.service.RepasService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Contrôleur REST du suivi de la consommation, sous {@code /api}.
 * <p>
 * Il fournit le journal d'une journée, le calendrier d'un mois et les statistiques
 * sur une période. Le calcul est fait par {@link RepasService}.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Suivi", description = "Journal quotidien et évolution de la consommation")
public class SuiviController {

    /** Service qui calcule les bilans. */
    private final RepasService repasService;

    /**
     * Renvoie les repas d'une journée et leur total.
     * <p>
     * {@code GET /api/journal?date=AAAA-MM-JJ}
     *
     * @param date le jour voulu ; aujourd'hui s'il est absent
     * @return le bilan du jour et la liste de ses repas
     */
    @GetMapping("/journal")
    @Operation(summary = "Journal d'une journée", description = "Les repas d'une journée et le total des calories et macronutriments.")
    public JournalDto journal(
            @Parameter(description = "Jour au format AAAA-MM-JJ, aujourd'hui par défaut")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return repasService.journal(date != null ? date : LocalDate.now());
    }

    /**
     * Renvoie le bilan de chaque jour d'un mois, pour le calendrier de l'interface.
     * <p>
     * {@code GET /api/calendrier?mois=AAAA-MM}
     *
     * @param mois le mois voulu ; le mois en cours s'il est absent
     * @return un bilan par jour du mois, y compris les jours sans repas
     */
    @GetMapping("/calendrier")
    @Operation(summary = "Calendrier d'un mois", description = "Bilan de chaque jour du mois, pour savoir quels jours contiennent des repas.")
    public List<BilanJourDto> calendrier(
            @Parameter(description = "Mois au format AAAA-MM, mois en cours par défaut")
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth mois) {
        return repasService.calendrier(mois != null ? mois : YearMonth.now());
    }

    /**
     * Renvoie l'évolution de la consommation sur les derniers jours.
     * <p>
     * {@code GET /api/statistiques?jours=7}
     *
     * @param jours le nombre de jours, ramené entre 1 et 365 (7 par défaut)
     * @return le bilan de chaque jour et les moyennes sur les jours qui contiennent des repas
     */
    @GetMapping("/statistiques")
    @Operation(summary = "Évolution de la consommation", description = "Bilan jour par jour sur les derniers jours et moyennes sur les jours renseignés.")
    public StatistiquesDto statistiques(
            @Parameter(description = "Nombre de jours (1 à 365)") @RequestParam(defaultValue = "7") int jours) {
        return repasService.statistiques(jours);
    }
}
