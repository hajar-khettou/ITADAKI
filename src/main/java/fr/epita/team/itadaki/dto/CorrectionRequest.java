package fr.epita.team.itadaki.dto;

import fr.epita.team.itadaki.model.Moment;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Corps de la requête de correction manuelle d'un repas ({@code PUT /api/repas/{id}}).
 *
 * @param nomPlat   le nouveau nom, obligatoire, 200 caractères au maximum
 * @param moment    le nouveau moment, facultatif
 * @param calories  les calories (kcal), positives ou nulles
 * @param glucides  les glucides (g), positifs ou nuls
 * @param lipides   les lipides (g), positifs ou nuls
 * @param proteines les protéines (g), positives ou nulles
 * @param fibres    les fibres (g), positives ou nulles
 */
public record CorrectionRequest(
        @NotBlank @Size(max = 200) String nomPlat,
        Moment moment,
        @NotNull @PositiveOrZero Double calories,
        @NotNull @PositiveOrZero Double glucides,
        @NotNull @PositiveOrZero Double lipides,
        @NotNull @PositiveOrZero Double proteines,
        @NotNull @PositiveOrZero Double fibres
) {
}
