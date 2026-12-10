package fr.epita.team.itadaki.service.impl;

import fr.epita.team.itadaki.dto.AnalyseIa;
import fr.epita.team.itadaki.exception.AnalyseImpossibleException;
import fr.epita.team.itadaki.model.Analyse;
import fr.epita.team.itadaki.model.Appreciation;
import fr.epita.team.itadaki.model.Repas;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.core.io.Resource;
import org.springframework.util.MimeType;

import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests unitaires de {@link AnalyseIaServiceImpl}, le service qui parle à l'IA.
 * <p>
 * Le {@link ChatClient} de Spring AI est remplacé par un mock : aucun appel réseau
 * vers Groq. On simule les réponses du modèle (JSON propre, JSON entouré de texte,
 * réponse illisible, panne) et on vérifie comment le service les traite.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("AnalyseIaServiceImpl")
class AnalyseIaServiceImplTest {

    /** Une réponse JSON valide, comme le modèle doit la renvoyer. */
    private static final String JSON_VALIDE = """
            {
              "estUnPlat": true,
              "nomPlat": "Couscous royal",
              "description": "Un couscous avec des légumes et de la viande.",
              "aliments": [
                {"nom": "Semoule", "emoji": "🍚", "quantiteGrammes": 200,
                 "caloriesPour100g": 112, "glucidesPour100g": 23, "lipidesPour100g": 0.2,
                 "proteinesPour100g": 3.8, "fibresPour100g": 1.4, "positionX": 40, "positionY": 60}
              ],
              "appreciation": "BON",
              "conseil": "Ajoute plus de légumes."
            }
            """;

    @Mock
    private ChatClient.Builder builder;

    @Mock
    private ChatClient chatClient;

    @Mock
    private ChatClient.ChatClientRequestSpec requete;

    @Mock
    private ChatClient.CallResponseSpec reponse;

    private AnalyseIaServiceImpl service;

    /** Branche la chaîne d'appels du ChatClient sur les mocks. */
    @BeforeEach
    void preparer() {
        when(builder.defaultSystem(anyString())).thenReturn(builder);
        when(builder.build()).thenReturn(chatClient);
        when(chatClient.prompt()).thenReturn(requete);
        when(requete.options(any())).thenReturn(requete);
        when(requete.user(any(Consumer.class))).thenReturn(requete);
        when(requete.call()).thenReturn(reponse);
        service = new AnalyseIaServiceImpl(builder);
    }

    /** Les consignes du nutritionniste sont données au modèle comme message système. */
    @Test
    @DisplayName("donne les consignes au modèle comme message système")
    void donneLesConsignes() {
        ArgumentCaptor<String> consignes = ArgumentCaptor.forClass(String.class);
        verify(builder).defaultSystem(consignes.capture());

        assertThat(consignes.getValue())
                .contains("nutritionniste")
                .contains("estUnPlat")
                .contains("pour 100 g")
                .contains("JSON");
    }

    /** Une réponse JSON propre est convertie en {@link AnalyseIa}. */
    @Test
    @DisplayName("convertit une réponse JSON en AnalyseIa")
    void convertitLeJson() {
        when(reponse.content()).thenReturn(JSON_VALIDE);

        AnalyseIa resultat = service.analyser(new byte[]{1, 2, 3}, "image/jpeg");

        assertThat(resultat.estUnPlat()).isTrue();
        assertThat(resultat.nomPlat()).isEqualTo("Couscous royal");
        assertThat(resultat.appreciation()).isEqualTo(Appreciation.BON);
        assertThat(resultat.aliments()).hasSize(1);
        assertThat(resultat.aliments().getFirst().quantiteGrammes()).isEqualTo(200.0);
        assertThat(resultat.aliments().getFirst().caloriesPour100g()).isEqualTo(112.0);
    }

    /**
     * Le raisonnement du modèle ({@code <think>…</think>}) et le texte autour du
     * JSON sont retirés avant la conversion.
     */
    @Test
    @DisplayName("enlève les balises <think> et le texte autour du JSON")
    void nettoieLaReponse() {
        when(reponse.content()).thenReturn("""
                <think>Je vois de la semoule, des légumes… c'est un couscous.</think>
                Voici mon analyse :
                ```json
                %s
                ```
                Bon appétit !
                """.formatted(JSON_VALIDE));

        AnalyseIa resultat = service.analyser(new byte[]{1}, "image/jpeg");

        assertThat(resultat.nomPlat()).isEqualTo("Couscous royal");
    }

    /** Une première réponse illisible est redemandée une fois. */
    @Test
    @DisplayName("réessaie une fois si la réponse est illisible")
    void reessaieUneFois() {
        when(reponse.content()).thenReturn("Désolé, je ne peux pas répondre.", JSON_VALIDE);

        AnalyseIa resultat = service.analyser(new byte[]{1}, "image/jpeg");

        assertThat(resultat.nomPlat()).isEqualTo("Couscous royal");
        verify(requete, times(2)).call();
    }

    /** Après deux réponses illisibles, l'analyse échoue avec un message clair. */
    @Test
    @DisplayName("abandonne après deux réponses illisibles")
    void abandonneApresDeuxEssais() {
        when(reponse.content()).thenReturn("pas du JSON", "toujours pas");

        assertThatThrownBy(() -> service.analyser(new byte[]{1}, "image/jpeg"))
                .isInstanceOf(AnalyseImpossibleException.class)
                .hasMessageContaining("illisible");
        verify(requete, times(2)).call();
    }

    /** Une réponse vide est refusée tout de suite. */
    @Test
    @DisplayName("refuse une réponse vide")
    void refuseReponseVide() {
        when(reponse.content()).thenReturn("   ");

        assertThatThrownBy(() -> service.analyser(new byte[]{1}, "image/jpeg"))
                .isInstanceOf(AnalyseImpossibleException.class)
                .hasMessageContaining("aucune réponse");
    }

    /** Une panne du service d'IA (réseau, clé invalide…) devient une erreur métier. */
    @Test
    @DisplayName("transforme une panne de l'IA en AnalyseImpossibleException")
    void panneDeLIa() {
        when(requete.call()).thenThrow(new RuntimeException("401 Unauthorized"));

        assertThatThrownBy(() -> service.analyser(new byte[]{1}, "image/jpeg"))
                .isInstanceOf(AnalyseImpossibleException.class)
                .hasMessageContaining("401 Unauthorized");
    }

    /**
     * La photo est jointe au message avec son type, et le message contient le
     * format JSON attendu.
     */
    @Test
    @DisplayName("joint la photo et le format JSON attendu au message")
    void jointLaPhoto() {
        when(reponse.content()).thenReturn(JSON_VALIDE);

        service.analyser(new byte[]{9, 9}, "image/png");

        ChatClient.PromptUserSpec message = messageEnvoye();
        ArgumentCaptor<String> texte = ArgumentCaptor.forClass(String.class);
        verify(message).text(texte.capture());
        assertThat(texte.getValue()).startsWith("Analyse ce plat.").contains("nomPlat");
        verify(message).media(any(MimeType.class), any(Resource.class));
    }

    /**
     * La réanalyse rappelle au modèle ses analyses précédentes et l'indication de
     * l'utilisateur, puisque le modèle n'a pas de mémoire entre deux appels.
     */
    @Test
    @DisplayName("réanalyse : rappelle les analyses précédentes et l'indication")
    void reanalyseAvecHistorique() {
        when(reponse.content()).thenReturn(JSON_VALIDE);
        Repas repas = new Repas();
        Analyse tajine = new Analyse();
        tajine.setNomPlat("Tajine de légumes");
        tajine.setAliments("Carotte, Courgette");
        tajine.setCalories(420);
        repas.ajouterAnalyse(tajine);

        service.reanalyser(new byte[]{1}, "image/jpeg", repas, "c'est un couscous");

        ArgumentCaptor<String> texte = ArgumentCaptor.forClass(String.class);
        verify(messageEnvoye()).text(texte.capture());
        assertThat(texte.getValue())
                .contains("Tes analyses précédentes de cette photo étaient incorrectes")
                .contains("Tajine de légumes (Carotte, Courgette) : 420 kcal")
                .contains("c'est un couscous");
    }

    /**
     * Rejoue la fonction qui construit le message utilisateur sur un faux message,
     * pour voir ce qui a été envoyé au modèle.
     *
     * @return le faux message, à vérifier avec Mockito
     */
    @SuppressWarnings("unchecked")
    private ChatClient.PromptUserSpec messageEnvoye() {
        ArgumentCaptor<Consumer<ChatClient.PromptUserSpec>> constructeur = ArgumentCaptor.forClass(Consumer.class);
        verify(requete).user(constructeur.capture());
        ChatClient.PromptUserSpec message = mock(ChatClient.PromptUserSpec.class, RETURNS_SELF);
        constructeur.getValue().accept(message);
        return message;
    }
}
