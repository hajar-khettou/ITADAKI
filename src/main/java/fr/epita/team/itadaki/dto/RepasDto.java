package fr.epita.team.itadaki.dto;

import fr.epita.team.itadaki.model.Appreciation;
import fr.epita.team.itadaki.model.Moment;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repas complet, tel qu'il est renvoyé par l'API.
 *
 * @param id                  l'identifiant du repas
 * @param nomPlat             le nom du plat
 * @param moment              le moment du repas
 * @param dateHeure           la date et l'heure de l'import
 * @param photoUrl            l'adresse de la photo dans l'API
 * @param calories            le total des calories (kcal)
 * @param glucides            le total des glucides (g)
 * @param lipides             le total des lipides (g)
 * @param proteines           le total des protéines (g)
 * @param fibres              le total des fibres (g)
 * @param appreciation        l'appréciation nutritionnelle
 * @param description         la description du plat
 * @param conseil             le conseil de l'IA
 * @param corrigeManuellement {@code true} si l'utilisateur a corrigé les valeurs à la main
 * @param aliments            les aliments du repas
 * @param analyses            toutes les analyses successives
 */
public record RepasDto(
        Long id,
        String nomPlat,
        Moment moment,
        LocalDateTime dateHeure,
        String photoUrl,
        double calories,
        double glucides,
        double lipides,
        double proteines,
        double fibres,
        Appreciation appreciation,
        String description,
        String conseil,
        boolean corrigeManuellement,
        List<AlimentDto> aliments,
        List<AnalyseDto> analyses
) {
}
