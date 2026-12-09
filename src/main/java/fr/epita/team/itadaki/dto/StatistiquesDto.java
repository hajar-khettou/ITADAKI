package fr.epita.team.itadaki.dto;

import java.util.List;

/**
 * Évolution de la consommation sur une période.
 *
 * @param jours            le bilan de chaque jour de la période
 * @param moyenneCalories  la moyenne des calories sur les jours qui contiennent des repas
 * @param moyenneGlucides  la moyenne des glucides
 * @param moyenneLipides   la moyenne des lipides
 * @param moyenneProteines la moyenne des protéines
 * @param moyenneFibres    la moyenne des fibres
 * @param totalRepas       le nombre total de repas sur la période
 */
public record StatistiquesDto(
        List<BilanJourDto> jours,
        double moyenneCalories,
        double moyenneGlucides,
        double moyenneLipides,
        double moyenneProteines,
        double moyenneFibres,
        int totalRepas
) {
}
