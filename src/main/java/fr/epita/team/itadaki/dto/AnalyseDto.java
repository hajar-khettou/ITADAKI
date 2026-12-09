package fr.epita.team.itadaki.dto;

import fr.epita.team.itadaki.model.Appreciation;

import java.time.LocalDateTime;

/**
 * Une analyse d'un repas, telle qu'elle est renvoyée par l'API.
 * <p>
 * Un repas garde toutes ses analyses : la première, puis une par réanalyse.
 *
 * @param id           l'identifiant de l'analyse
 * @param numero       le numéro de l'analyse pour ce repas (1, 2, 3...)
 * @param dateHeure    la date et l'heure de l'analyse
 * @param indications  les indications données par l'utilisateur, ou {@code null} pour la première
 * @param nomPlat      le nom du plat reconnu
 * @param description  la description du plat
 * @param aliments     les noms des aliments, séparés par des virgules
 * @param calories     le total des calories (kcal)
 * @param glucides     le total des glucides (g)
 * @param lipides      le total des lipides (g)
 * @param proteines    le total des protéines (g)
 * @param fibres       le total des fibres (g)
 * @param appreciation l'appréciation nutritionnelle
 */
public record AnalyseDto(
        Long id,
        int numero,
        LocalDateTime dateHeure,
        String indications,
        String nomPlat,
        String description,
        String aliments,
        double calories,
        double glucides,
        double lipides,
        double proteines,
        double fibres,
        Appreciation appreciation
) {
}
