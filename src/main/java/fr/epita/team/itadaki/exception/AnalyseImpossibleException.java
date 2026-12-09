package fr.epita.team.itadaki.exception;

/**
 * Levée quand l'IA ne peut pas analyser la photo : aucun plat reconnu, réponse illisible
 * ou service d'IA injoignable. Elle donne une réponse HTTP 422.
 */
public class AnalyseImpossibleException extends RuntimeException {

    /**
     * Crée l'exception avec un message pour l'utilisateur.
     *
     * @param message le message affiché dans l'interface
     */
    public AnalyseImpossibleException(String message) {
        super(message);
    }

    /**
     * Crée l'exception avec un message et l'erreur d'origine.
     *
     * @param message le message affiché dans l'interface
     * @param cause   l'erreur qui a empêché l'analyse
     */
    public AnalyseImpossibleException(String message, Throwable cause) {
        super(message, cause);
    }
}
