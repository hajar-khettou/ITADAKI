package fr.epita.team.itadaki.repository;

import fr.epita.team.itadaki.model.Aliment;
import fr.epita.team.itadaki.model.Analyse;
import fr.epita.team.itadaki.model.Appreciation;
import fr.epita.team.itadaki.model.Moment;
import fr.epita.team.itadaki.model.Photo;
import fr.epita.team.itadaki.model.Repas;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests du {@link RepasRepository} avec une vraie base H2 en mémoire.
 * <p>
 * {@code @DataJpaTest} ne démarre que la partie JPA de l'application (pas le web,
 * pas l'IA) et annule chaque test à la fin : les tests ne se gênent pas entre eux
 * et ne touchent pas à la vraie base {@code ./data/itadaki}.
 */
@DataJpaTest
@DisplayName("RepasRepository")
class RepasRepositoryTest {

    @Autowired
    private RepasRepository repasRepository;

    @Autowired
    private EntityManager entityManager;

    /** L'historique est trié du plus récent au plus ancien. */
    @Test
    @DisplayName("historique : du plus récent au plus ancien")
    void historiqueTrie() {
        enregistrer("Petit-déjeuner", LocalDateTime.of(2026, 12, 7, 8, 0));
        enregistrer("Dîner", LocalDateTime.of(2026, 12, 7, 20, 0));
        enregistrer("Déjeuner", LocalDateTime.of(2026, 12, 7, 12, 0));

        List<Repas> historique = repasRepository.findAllByOrderByDateHeureDesc();

        assertThat(historique).extracting(Repas::getNomPlat)
                .containsExactly("Dîner", "Déjeuner", "Petit-déjeuner");
    }

    /** La recherche par période ne garde que les repas entre les deux dates, triés. */
    @Test
    @DisplayName("recherche entre deux dates : filtre et trie dans l'ordre chronologique")
    void rechercheEntreDeuxDates() {
        LocalDate jour = LocalDate.of(2026, 12, 9);
        enregistrer("Veille", jour.minusDays(1).atTime(23, 59));
        enregistrer("Soir", jour.atTime(21, 0));
        enregistrer("Minuit", jour.atStartOfDay());
        enregistrer("Midi", jour.atTime(12, 0));
        enregistrer("Lendemain", jour.plusDays(1).atStartOfDay());

        List<Repas> duJour = repasRepository.findByDateHeureBetweenOrderByDateHeureAsc(
                jour.atStartOfDay(), jour.plusDays(1).atStartOfDay().minusNanos(1));

        assertThat(duJour).extracting(Repas::getNomPlat).containsExactly("Minuit", "Midi", "Soir");
    }

    /** Un repas est relu avec sa photo, ses aliments (dans l'ordre) et ses analyses. */
    @Test
    @DisplayName("enregistre et relit un repas avec sa photo, ses aliments et ses analyses")
    void relitUnRepasComplet() {
        Repas repas = enregistrer("Poulet au riz", LocalDateTime.of(2026, 12, 9, 12, 30));
        viderLeCache();

        Repas relu = repasRepository.findById(repas.getId()).orElseThrow();

        assertThat(relu.getPhoto().getContenu()).containsExactly(1, 2, 3);
        assertThat(relu.getPhoto().getType()).isEqualTo("image/jpeg");
        assertThat(relu.getAliments()).extracting(Aliment::getNom).containsExactly("Riz", "Poulet");
        assertThat(relu.getAnalyses()).hasSize(2);
        assertThat(relu.getAnalyses()).extracting(Analyse::getNumero).containsExactly(1, 2);
        assertThat(relu.getMoment()).isEqualTo(Moment.DEJEUNER);
    }

    /** Supprimer un repas supprime aussi sa photo et ses analyses (cascade). */
    @Test
    @DisplayName("supprimer un repas supprime aussi sa photo et ses analyses")
    void suppressionEnCascade() {
        Repas repas = enregistrer("Soupe", LocalDateTime.of(2026, 12, 9, 19, 0));
        viderLeCache();

        repasRepository.delete(repasRepository.findById(repas.getId()).orElseThrow());
        viderLeCache();

        assertThat(repasRepository.count()).isZero();
        assertThat(compter("Photo")).isZero();
        assertThat(compter("Analyse")).isZero();
    }

    /**
     * Enregistre un repas complet : photo, deux aliments et deux analyses.
     *
     * @param nom       le nom du plat
     * @param dateHeure la date et l'heure du repas
     * @return le repas enregistré
     */
    private Repas enregistrer(String nom, LocalDateTime dateHeure) {
        Repas repas = new Repas();
        repas.setNomPlat(nom);
        repas.setDateHeure(dateHeure);
        repas.setMoment(Moment.depuisHeure(dateHeure.toLocalTime()));
        repas.setPhoto(new Photo(new byte[]{1, 2, 3}, "image/jpeg"));
        repas.setCalories(500);
        repas.setAppreciation(Appreciation.BON);
        repas.getAliments().add(new Aliment("Riz", "🍚", 150, 195, 40, 60));
        repas.getAliments().add(new Aliment("Poulet", "🍗", 120, 198, 60, 40));
        repas.ajouterAnalyse(analyse(nom));
        repas.ajouterAnalyse(analyse(nom + " (corrigé)"));
        return repasRepository.saveAndFlush(repas);
    }

    /**
     * Crée une analyse.
     *
     * @param nom le nom du plat trouvé
     * @return l'analyse
     */
    private static Analyse analyse(String nom) {
        Analyse analyse = new Analyse();
        analyse.setNomPlat(nom);
        analyse.setDateHeure(LocalDateTime.now());
        analyse.setAppreciation(Appreciation.BON);
        return analyse;
    }

    /** Écrit tout en base puis vide le cache JPA, pour relire depuis la base. */
    private void viderLeCache() {
        entityManager.flush();
        entityManager.clear();
    }

    /**
     * Compte les lignes d'une entité.
     *
     * @param entite le nom de l'entité JPA
     * @return le nombre de lignes
     */
    private long compter(String entite) {
        return entityManager.createQuery("select count(e) from " + entite + " e", Long.class).getSingleResult();
    }
}
