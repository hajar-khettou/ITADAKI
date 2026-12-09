package fr.epita.team.itadaki.dto;

/**
 * Aliment tel que l'IA le décrit dans sa réponse JSON.
 * <p>
 * Les valeurs nutritionnelles sont données pour 100 g : c'est le serveur qui les
 * multiplie par la quantité, car les modèles se trompent souvent dans les calculs.
 *
 * @param nom                le nom de l'aliment, en français
 * @param emoji              un emoji qui le représente
 * @param quantiteGrammes    la quantité estimée sur la photo, en grammes
 * @param caloriesPour100g   les calories pour 100 g (kcal)
 * @param glucidesPour100g   les glucides pour 100 g (g)
 * @param lipidesPour100g    les lipides pour 100 g (g)
 * @param proteinesPour100g  les protéines pour 100 g (g)
 * @param fibresPour100g     les fibres pour 100 g (g)
 * @param positionX          la position horizontale sur la photo, en %
 * @param positionY          la position verticale sur la photo, en %
 */
public record AlimentIa(
        String nom,
        String emoji,
        double quantiteGrammes,
        double caloriesPour100g,
        double glucidesPour100g,
        double lipidesPour100g,
        double proteinesPour100g,
        double fibresPour100g,
        double positionX,
        double positionY
) {
}
