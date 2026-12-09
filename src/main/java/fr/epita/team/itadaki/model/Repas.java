package fr.epita.team.itadaki.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.OrderColumn;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Un repas : la photo d'un plat et le résultat de son analyse.
 * <p>
 * Le repas contient les valeurs actuelles (dernière analyse ou correction manuelle),
 * la liste de ses aliments et l'historique de toutes ses analyses. Supprimer un repas
 * supprime aussi sa photo, ses aliments et ses analyses (cascade).
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Repas {

    /** Identifiant généré par la base. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Nom du plat. */
    private String nomPlat;

    /** Moment du repas (petit-déjeuner, déjeuner, collation ou dîner). */
    @Enumerated(EnumType.STRING)
    private Moment moment;

    /** Date et heure de l'import de la photo. */
    private LocalDateTime dateHeure;

    /** Photo du plat, chargée seulement quand on en a besoin. */
    @OneToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true, optional = false)
    @JoinColumn(name = "photo_id")
    private Photo photo;

    /** Total des calories (kcal). */
    private double calories;

    /** Total des glucides (g). */
    private double glucides;

    /** Total des lipides (g). */
    private double lipides;

    /** Total des protéines (g). */
    private double proteines;

    /** Total des fibres (g). */
    private double fibres;

    /** Appréciation nutritionnelle. */
    @Enumerated(EnumType.STRING)
    private Appreciation appreciation;

    /** Description du plat rédigée par l'IA. */
    @Column(length = 2000)
    private String description;

    /** Conseil de l'IA pour manger plus sainement. */
    @Column(length = 1000)
    private String conseil;

    /** {@code true} si l'utilisateur a corrigé les valeurs à la main. */
    private boolean corrigeManuellement;

    /** Aliments du plat, dans l'ordre donné par l'IA. */
    @ElementCollection
    @CollectionTable(name = "repas_aliment", joinColumns = @JoinColumn(name = "repas_id"))
    @OrderColumn(name = "ordre")
    private List<Aliment> aliments = new ArrayList<>();

    /** Toutes les analyses du repas, de la première à la dernière. */
    @OneToMany(mappedBy = "repas", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("numero ASC")
    private List<Analyse> analyses = new ArrayList<>();

    /**
     * Ajoute une analyse à l'historique du repas.
     * <p>
     * Relie l'analyse à ce repas et lui donne le numéro suivant.
     *
     * @param analyse la nouvelle analyse
     */
    public void ajouterAnalyse(Analyse analyse) {
        analyse.setRepas(this);
        analyse.setNumero(analyses.size() + 1);
        analyses.add(analyse);
    }
}
