package fr.epita.team.itadaki.dto;

/**
 * Aliment d'un repas, tel qu'il est renvoyé par l'API.
 *
 * @param nom             le nom de l'aliment
 * @param emoji           un emoji qui le représente
 * @param quantiteGrammes la quantité estimée, en grammes
 * @param calories        les calories de cette quantité (kcal)
 * @param positionX       la position horizontale sur la photo, en % (0 = gauche)
 * @param positionY       la position verticale sur la photo, en % (0 = haut)
 */
public record AlimentDto(
        String nom,
        String emoji,
        double quantiteGrammes,
        double calories,
        double positionX,
        double positionY
) {
}
