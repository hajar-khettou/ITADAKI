package fr.epita.team.itadaki.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.stream.Collectors;

/**
 * Transforme les exceptions en réponses d'erreur JSON au format « Problem Details » (RFC 9457).
 * <p>
 * Chaque réponse contient un statut HTTP, un titre et un détail lisible ; l'interface web
 * affiche ce détail à l'utilisateur.
 */
@RestControllerAdvice
public class GestionnaireErreurs {

    /**
     * Repas inexistant : 404.
     *
     * @param e l'exception levée
     * @return la réponse d'erreur
     */
    @ExceptionHandler(RepasIntrouvableException.class)
    public ProblemDetail repasIntrouvable(RepasIntrouvableException e) {
        return probleme(HttpStatus.NOT_FOUND, "Repas introuvable", e.getMessage());
    }

    /**
     * Photo absente ou illisible : 400.
     *
     * @param e l'exception levée
     * @return la réponse d'erreur
     */
    @ExceptionHandler(PhotoInvalideException.class)
    public ProblemDetail photoInvalide(PhotoInvalideException e) {
        return probleme(HttpStatus.BAD_REQUEST, "Photo invalide", e.getMessage());
    }

    /**
     * Analyse impossible : 422.
     *
     * @param e l'exception levée
     * @return la réponse d'erreur
     */
    @ExceptionHandler(AnalyseImpossibleException.class)
    public ProblemDetail analyseImpossible(AnalyseImpossibleException e) {
        return probleme(HttpStatus.UNPROCESSABLE_CONTENT, "Analyse impossible", e.getMessage());
    }

    /**
     * Photo de plus de 15 Mo : 413.
     *
     * @param e l'exception levée par Spring
     * @return la réponse d'erreur
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ProblemDetail photoTropLourde(MaxUploadSizeExceededException e) {
        return probleme(HttpStatus.CONTENT_TOO_LARGE, "Photo trop lourde", "La photo ne doit pas dépasser 15 Mo.");
    }

    /**
     * Données refusées par la validation (champ vide, valeur négative...) : 400.
     * Le détail liste chaque champ en erreur.
     *
     * @param e l'exception levée par Spring
     * @return la réponse d'erreur
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail donneesInvalides(MethodArgumentNotValidException e) {
        String detail = e.getBindingResult().getFieldErrors().stream()
                .map(erreur -> erreur.getField() + " : " + erreur.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return probleme(HttpStatus.BAD_REQUEST, "Données invalides", detail);
    }

    /**
     * Corps de requête absent ou JSON mal formé : 400.
     *
     * @param e l'exception levée par Spring
     * @return la réponse d'erreur
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail corpsIllisible(HttpMessageNotReadableException e) {
        return probleme(HttpStatus.BAD_REQUEST, "Données invalides", "Le corps de la requête est incomplet ou mal formé.");
    }

    /**
     * Construit une réponse d'erreur.
     *
     * @param statut le statut HTTP
     * @param titre  le titre court de l'erreur
     * @param detail l'explication pour l'utilisateur
     * @return la réponse d'erreur
     */
    private ProblemDetail probleme(HttpStatus statut, String titre, String detail) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(statut, detail);
        probleme.setTitle(titre);
        return probleme;
    }
}
