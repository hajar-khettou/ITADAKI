package fr.epita.team.itadaki.dto;

import fr.epita.team.itadaki.model.Moment;
import jakarta.validation.constraints.NotNull;

/**
 * Corps de la requête de changement de moment ({@code PATCH /api/repas/{id}/moment}).
 *
 * @param moment le nouveau moment, obligatoire
 */
public record MomentRequest(
        @NotNull Moment moment
) {
}
