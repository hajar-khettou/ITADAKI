package fr.epita.team.itadaki.dto;

import fr.epita.team.itadaki.model.Appreciation;

import java.util.List;

/**
 * Réponse complète de l'IA pour une photo, lue depuis son JSON.
 * <p>
 * Spring AI génère le schéma JSON de ce record et l'envoie au modèle pour qu'il le respecte.
 *
 * @param estUnPlat    {@code true} si la photo montre bien de la nourriture
 * @param nomPlat      un nom court pour le plat
 * @param description  une description du plat en 3 ou 4 phrases
 * @param aliments     les aliments visibles, avec leurs valeurs pour 100 g
 * @param appreciation l'appréciation nutritionnelle du plat
 * @param conseil      un conseil court pour manger plus sainement
 */
public record AnalyseIa(
        boolean estUnPlat,
        String nomPlat,
        String description,
        List<AlimentIa> aliments,
        Appreciation appreciation,
        String conseil
) {
}
