package fr.epita.team.itadaki.service.impl;

import fr.epita.team.itadaki.dto.AnalyseIa;
import fr.epita.team.itadaki.exception.AnalyseImpossibleException;
import fr.epita.team.itadaki.model.Analyse;
import fr.epita.team.itadaki.model.Repas;
import fr.epita.team.itadaki.service.AnalyseIaService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeType;

import java.util.stream.Collectors;

/**
 * Implémentation du service d'IA avec Spring AI.
 * <p>
 * Le {@link ChatClient} parle à l'API Groq, qui est compatible avec l'API d'OpenAI
 * (adresse et modèle dans application.properties). On envoie la photo et une consigne,
 * le modèle répond en JSON, et ce JSON est transformé en objet {@link AnalyseIa}.
 * <p>
 * Le modèle ne calcule pas les totaux : il donne, pour chaque aliment, la quantité en grammes
 * et les valeurs pour 100 g. C'est RepasServiceImpl qui fait les calculs, car les modèles
 * se trompent souvent sur les additions.
 */
@Slf4j
@Service
public class AnalyseIaServiceImpl implements AnalyseIaService {

    /** Consignes données au modèle avant chaque demande (message système). */
    // Message « système » envoyé avant chaque demande : il fixe le rôle du modèle
    // (nutritionniste) et la liste exacte des champs à remplir dans le JSON.
    private static final String CONSIGNES = """
            Tu es un nutritionniste expert. On te montre la photo d'une assiette ou d'un plat.
            Ta mission :
            - indiquer si la photo montre bien de la nourriture (estUnPlat) ;
            - donner un nom court et appétissant au plat, en français (nomPlat) ;
            - rédiger une description du plat en français (description), en 3 à 4 phrases :
              ce que c'est (origine ou type de cuisine si on la reconnaît), comment il semble préparé
              (cru, grillé, frit, mijoté, en sauce...), ses principaux ingrédients et l'accompagnement,
              puis ses points forts et ses points d'attention sur le plan nutritionnel ;
            - lister chaque aliment visible (aliments) avec :
              son nom en français, un emoji qui le représente, sa quantité estimée en grammes (portion réaliste),
              ses valeurs nutritionnelles pour 100 g d'après les tables de référence (Ciqual, USDA) :
              calories (kcal), glucides, lipides, protéines et fibres (en grammes),
              et sa position approximative sur la photo : positionX et positionY en pourcentage
              (0 = bord gauche ou haut, 100 = bord droit ou bas), au centre de l'aliment ;
            - donner une appréciation nutritionnelle : EXCELLENT, BON, MOYEN ou A_LIMITER ;
            - donner un conseil court et bienveillant (une ou deux phrases) pour manger plus sainement.
            Si la photo ne montre pas de nourriture, mets estUnPlat à false, la liste d'aliments vide et toutes les valeurs à 0.
            Réponds uniquement avec le JSON demandé, sans texte autour.
            """;

    /** Nombre maximal d'appels au modèle pour une même demande. */
    // Nombre d'appels au maximum : si la première réponse n'est pas un JSON lisible,
    // on redemande une fois avant d'abandonner.
    private static final int ESSAIS_MAX = 2;

    /** Format de réponse demandé à l'API : un objet JSON. */
    // Demande à l'API de répondre avec un objet JSON (mode « JSON » d'OpenAI, aussi proposé par Groq).
    private static final OpenAiChatModel.ResponseFormat FORMAT_JSON = OpenAiChatModel.ResponseFormat.builder()
            .type(OpenAiChatModel.ResponseFormat.Type.JSON_OBJECT)
            .build();

    /** Client Spring AI qui envoie les demandes au modèle. */
    private final ChatClient chatClient;

    /**
     * Crée le service avec un {@link ChatClient} qui envoie toujours les consignes.
     *
     * @param chatClientBuilder le constructeur de ChatClient fourni par Spring AI
     */
    // Spring AI fournit un ChatClient.Builder déjà configuré avec la clé et le modèle.
    // On y ajoute les consignes comme message système par défaut : elles partent avec chaque appel.
    public AnalyseIaServiceImpl(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.defaultSystem(CONSIGNES).build();
    }

    /**
     * {@inheritDoc}
     */
    // Première analyse : la photo seule, avec une demande courte.
    @Override
    public AnalyseIa analyser(byte[] photo, String typeMime) {
        return interroger(photo, typeMime, "Analyse ce plat.");
    }

    /**
     * {@inheritDoc}
     * <p>
     * Les analyses précédentes sont résumées dans la demande, avec les indications de l'utilisateur.
     */
    // Nouvelle analyse : le modèle ne garde aucune mémoire entre deux appels.
    // On lui rappelle donc ses analyses précédentes (jugées fausses) et on ajoute
    // les indications de l'utilisateur, pour qu'il ne refasse pas la même erreur.
    @Override
    public AnalyseIa reanalyser(byte[] photo, String typeMime, Repas repas, String indications) {
        String historique = repas.getAnalyses().stream()
                .map(this::resumer)
                .collect(Collectors.joining("\n"));
        String demande = """
                Tes analyses précédentes de cette photo étaient incorrectes :
                %s

                L'utilisateur t'indique : "%s"

                Refais l'analyse complète du plat en tenant compte de ses indications.
                """.formatted(historique, indications);
        return interroger(photo, typeMime, demande);
    }

    /**
     * Envoie la demande au modèle et convertit sa réponse, avec une nouvelle tentative
     * si le JSON est illisible.
     *
     * @param photo    les octets de l'image
     * @param typeMime le type de l'image
     * @param demande  le texte de la demande
     * @return l'analyse lue dans la réponse
     * @throws AnalyseImpossibleException si la réponse reste illisible après {@link #ESSAIS_MAX} essais
     */
    // Envoie la demande et transforme la réponse en AnalyseIa.
    private AnalyseIa interroger(byte[] photo, String typeMime, String demande) {
        // Le convertisseur sait décrire le format attendu (schéma JSON du record AnalyseIa)
        // et relire la réponse du modèle pour remplir ce record.
        BeanOutputConverter<AnalyseIa> convertisseur = new BeanOutputConverter<>(AnalyseIa.class);
        for (int essai = 1; ; essai++) {
            // Le schéma JSON est ajouté à la fin de la demande pour que le modèle le respecte.
            String reponse = appeler(photo, typeMime, demande + "\n\n" + convertisseur.getFormat());
            try {
                return convertisseur.convert(nettoyer(reponse));
            } catch (Exception e) {
                // Réponse mal formée (texte autour, JSON coupé...) : on réessaie, puis on abandonne.
                log.warn("Réponse illisible du modèle (essai {}/{}) : {}", essai, ESSAIS_MAX, reponse);
                if (essai >= ESSAIS_MAX) {
                    throw new AnalyseImpossibleException("La réponse de l'IA est illisible, réessaie.", e);
                }
            }
        }
    }

    /**
     * Appelle le modèle avec le texte et la photo.
     *
     * @param photo    les octets de l'image
     * @param typeMime le type de l'image
     * @param texte    le texte de la demande, avec le schéma JSON attendu
     * @return le texte de la réponse du modèle
     * @throws AnalyseImpossibleException si l'appel échoue ou si la réponse est vide
     */
    // Fait l'appel HTTP au modèle et renvoie le texte de sa réponse.
    private String appeler(byte[] photo, String typeMime, String texte) {
        String reponse;
        try {
            reponse = chatClient.prompt()
                    // Réponse attendue au format JSON.
                    .options(OpenAiChatOptions.builder().responseFormat(FORMAT_JSON))
                    // Message « utilisateur » : le texte de la demande + l'image jointe (modèle multimodal).
                    .user(u -> u.text(texte).media(MimeType.valueOf(typeMime), new ByteArrayResource(photo)))
                    // call() attend la réponse complète (pas de streaming), content() en garde le texte.
                    .call()
                    .content();
        } catch (Exception e) {
            // Erreur réseau, clé invalide, quota dépassé... : on la transforme en erreur claire pour l'interface.
            log.error("Erreur lors de l'appel au modèle", e);
            throw new AnalyseImpossibleException("Le service d'IA n'a pas pu analyser la photo : " + e.getMessage(), e);
        }
        // Une réponse vide ne peut pas être analysée.
        if (reponse == null || reponse.isBlank()) {
            throw new AnalyseImpossibleException("Le service d'IA n'a renvoyé aucune réponse.");
        }
        return reponse;
    }

    /**
     * Isole le JSON dans la réponse du modèle.
     *
     * @param reponse la réponse brute
     * @return le texte entre la première « { » et la dernière « } »
     */
    // Certains modèles écrivent leur raisonnement entre <think> et </think>, ou ajoutent
    // du texte autour du JSON. On enlève tout ça et on garde ce qui va de la première « { »
    // à la dernière « } ».
    private String nettoyer(String reponse) {
        String texte = reponse.replaceAll("(?s)<think>.*?</think>", "").trim();
        int debut = texte.indexOf('{');
        int fin = texte.lastIndexOf('}');
        if (debut >= 0 && fin > debut) {
            return texte.substring(debut, fin + 1);
        }
        return texte;
    }

    /**
     * Résume une analyse en une ligne.
     *
     * @param analyse l'analyse précédente
     * @return le résumé : plat, aliments, calories et macronutriments
     */
    // Résume une analyse précédente en une ligne, pour la rappeler au modèle lors d'une réanalyse.
    private String resumer(Analyse analyse) {
        return "- %s (%s) : %.0f kcal, %.0f g de glucides, %.0f g de lipides, %.0f g de protéines".formatted(
                analyse.getNomPlat(),
                analyse.getAliments(),
                analyse.getCalories(),
                analyse.getGlucides(),
                analyse.getLipides(),
                analyse.getProteines());
    }
}
