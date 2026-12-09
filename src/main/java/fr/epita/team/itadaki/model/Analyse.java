package fr.epita.team.itadaki.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Une analyse d'un repas par l'IA.
 * <p>
 * Chaque repas garde l'historique de ses analyses : la première, puis une par réanalyse.
 * On peut ainsi voir ce que l'IA avait proposé avant la correction de l'utilisateur.
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Analyse {

    /** Identifiant généré par la base. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Repas auquel appartient l'analyse. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "repas_id")
    private Repas repas;

    /** Numéro de l'analyse pour ce repas, à partir de 1. */
    private int numero;

    /** Date et heure de l'analyse. */
    private LocalDateTime dateHeure;

    /** Indications de l'utilisateur ; {@code null} pour la première analyse. */
    @Column(length = 1000)
    private String indications;

    /** Nom du plat proposé par l'IA. */
    private String nomPlat;

    /** Description du plat. */
    @Column(length = 2000)
    private String description;

    /** Noms des aliments, séparés par des virgules. */
    @Column(length = 1000)
    private String aliments;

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
}
