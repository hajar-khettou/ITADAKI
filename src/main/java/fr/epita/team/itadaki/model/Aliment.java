package fr.epita.team.itadaki.model;

import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Aliment d'un repas, avec sa quantité, ses calories et sa position sur la photo.
 * <p>
 * C'est un objet intégré ({@code @Embeddable}) : il n'a pas d'identifiant propre et
 * il est stocké dans la table {@code REPAS_ALIMENT}, rattachée au repas.
 */
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Aliment {

    /** Nom de l'aliment. */
    private String nom;

    /** Emoji affiché dans l'interface. */
    private String emoji;

    /** Quantité estimée, en grammes. */
    private double quantiteGrammes;

    /** Calories de cette quantité (kcal), calculées par le serveur. */
    private double calories;

    /** Position horizontale de l'étiquette sur la photo, en % (5 à 95). */
    private double positionX;

    /** Position verticale de l'étiquette sur la photo, en % (5 à 95). */
    private double positionY;
}
