package fr.epita.team.itadaki.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests unitaires de {@link Moment#depuisHeure(LocalTime)} : le moment du repas
 * déduit de l'heure quand l'utilisateur ne le choisit pas.
 * <p>
 * On teste surtout les limites de chaque tranche horaire (5 h, 11 h, 15 h, 18 h),
 * là où une erreur de {@code <} ou {@code <=} se verrait.
 */
@DisplayName("Moment.depuisHeure")
class MomentTest {

    /**
     * Vérifie le moment renvoyé pour une heure donnée.
     *
     * @param heure   l'heure testée
     * @param attendu le moment attendu
     */
    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({
            // Petit-déjeuner : de 5 h à 10 h 59
            "05:00, PETIT_DEJEUNER",
            "08:30, PETIT_DEJEUNER",
            "10:59, PETIT_DEJEUNER",
            // Déjeuner : de 11 h à 14 h 59
            "11:00, DEJEUNER",
            "12:30, DEJEUNER",
            "14:59, DEJEUNER",
            // Collation : de 15 h à 17 h 59
            "15:00, COLLATION",
            "16:26, COLLATION",
            "17:59, COLLATION",
            // Dîner : de 18 h à 4 h 59 (la nuit compte comme dîner)
            "18:00, DINER",
            "21:00, DINER",
            "23:59, DINER",
            "00:00, DINER",
            "04:59, DINER"
    })
    void deduitLeMomentDeLHeure(LocalTime heure, Moment attendu) {
        assertThat(Moment.depuisHeure(heure)).isEqualTo(attendu);
    }
}
