package fr.epita.team.itadaki.dto;

import java.time.LocalDate;

/**
 * Total des repas d'une journée.
 *
 * @param date        le jour
 * @param calories    le total des calories (kcal)
 * @param glucides    le total des glucides (g)
 * @param lipides     le total des lipides (g)
 * @param proteines   le total des protéines (g)
 * @param fibres      le total des fibres (g)
 * @param nombreRepas le nombre de repas ce jour-là
 */
public record BilanJourDto(
        LocalDate date,
        double calories,
        double glucides,
        double lipides,
        double proteines,
        double fibres,
        int nombreRepas
) {
}
