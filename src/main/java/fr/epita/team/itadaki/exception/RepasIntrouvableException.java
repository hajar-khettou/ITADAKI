package fr.epita.team.itadaki.exception;

/**
 * Levée quand aucun repas ne correspond à l'identifiant demandé. Elle donne une réponse HTTP 404.
 */
public class RepasIntrouvableException extends RuntimeException {

    /**
     * Crée l'exception.
     *
     * @param id l'identifiant introuvable
     */
    public RepasIntrouvableException(Long id) {
        super("Aucun repas avec l'identifiant " + id);
    }
}
