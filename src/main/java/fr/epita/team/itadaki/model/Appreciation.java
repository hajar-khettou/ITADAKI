package fr.epita.team.itadaki.model;

/**
 * Appréciation nutritionnelle d'un plat, donnée par l'IA.
 */
public enum Appreciation {
    /** Plat très équilibré. */
    EXCELLENT,
    /** Plat plutôt équilibré. */
    BON,
    /** Plat correct, à compléter. Valeur par défaut si l'IA n'en donne pas. */
    MOYEN,
    /** Plat trop riche, à consommer avec modération. */
    A_LIMITER
}
