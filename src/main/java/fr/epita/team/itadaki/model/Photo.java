package fr.epita.team.itadaki.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Photo d'un repas, stockée en base sous forme d'octets.
 * <p>
 * Elle est dans une table à part pour ne pas être chargée à chaque lecture d'un repas
 * (relation {@code LAZY} depuis {@link Repas}).
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Photo {

    /** Identifiant généré par la base. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Contenu de l'image (en général un JPEG redimensionné à 1280 px). */
    @Lob
    @Column(columnDefinition = "BLOB")
    private byte[] contenu;

    /** Type de l'image, par exemple {@code image/jpeg}. */
    private String type;

    /**
     * Crée une photo pas encore enregistrée.
     *
     * @param contenu les octets de l'image
     * @param type    le type de l'image
     */
    public Photo(byte[] contenu, String type) {
        this.contenu = contenu;
        this.type = type;
    }
}
