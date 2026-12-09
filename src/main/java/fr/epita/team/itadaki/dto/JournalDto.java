package fr.epita.team.itadaki.dto;

import java.util.List;

/**
 * Journal d'une journée : le total et la liste des repas.
 *
 * @param bilan le total de la journée
 * @param repas les repas de la journée, dans l'ordre chronologique
 */
public record JournalDto(
        BilanJourDto bilan,
        List<RepasDto> repas
) {
}
