package fr.epita.team.itadaki.model;

import java.time.LocalTime;

/**
 * Moment de la journée auquel un repas est pris.
 */
public enum Moment {
    /** Petit-déjeuner. */
    PETIT_DEJEUNER,
    /** Déjeuner. */
    DEJEUNER,
    /** Collation ou goûter. */
    COLLATION,
    /** Dîner. */
    DINER;

    /**
     * Devine le moment d'un repas à partir de l'heure, quand l'utilisateur ne l'a pas choisi.
     * <ul>
     *   <li>de 5 h à 11 h : petit-déjeuner ;</li>
     *   <li>de 11 h à 15 h : déjeuner ;</li>
     *   <li>de 15 h à 18 h : collation ;</li>
     *   <li>le reste du temps (soir et nuit) : dîner.</li>
     * </ul>
     *
     * @param heure l'heure du repas
     * @return le moment correspondant
     */
    public static Moment depuisHeure(LocalTime heure) {
        int h = heure.getHour();
        if (h >= 5 && h < 11) {
            return PETIT_DEJEUNER;
        }
        if (h >= 11 && h < 15) {
            return DEJEUNER;
        }
        if (h >= 15 && h < 18) {
            return COLLATION;
        }
        return DINER;
    }
}
