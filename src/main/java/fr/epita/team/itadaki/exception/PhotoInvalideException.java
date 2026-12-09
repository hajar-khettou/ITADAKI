package fr.epita.team.itadaki.exception;

/**
 * Levée quand la photo envoyée est absente, n'est pas une image ou ne peut pas être lue.
 * Elle donne une réponse HTTP 400.
 */
public class PhotoInvalideException extends RuntimeException {

    /**
     * Crée l'exception.
     *
     * @param message le message affiché dans l'interface
     */
    public PhotoInvalideException(String message) {
        super(message);
    }
}
