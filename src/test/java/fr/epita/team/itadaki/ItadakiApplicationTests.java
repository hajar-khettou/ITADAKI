package fr.epita.team.itadaki;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Vérifie que l'application démarre.
 * <p>
 * Le test utilise une base H2 en mémoire et une fausse clé d'API : il n'appelle pas l'IA
 * et ne touche pas aux données de {@code ./data}.
 */
@SpringBootTest(properties = {
        "spring.ai.openai.api-key=test",
        "spring.datasource.url=jdbc:h2:mem:itadaki-test"
})
class ItadakiApplicationTests {

    /** Le contexte Spring se charge sans erreur. */
    @Test
    void contextLoads() {
    }
}
