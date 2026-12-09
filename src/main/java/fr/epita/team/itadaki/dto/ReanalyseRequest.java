package fr.epita.team.itadaki.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Corps de la requête de réanalyse ({@code POST /api/repas/{id}/reanalyse}).
 *
 * @param indications ce que l'utilisateur explique à l'IA, obligatoire, 1000 caractères au maximum
 */
public record ReanalyseRequest(
        @NotBlank @Size(max = 1000) String indications
) {
}
