package fr.epita.team.itadaki.repository;

import fr.epita.team.itadaki.model.Repas;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Accès aux repas en base de données.
 * <p>
 * Spring Data JPA écrit les requêtes à partir du nom des méthodes ; les opérations
 * de base (save, findById, delete...) viennent de {@link JpaRepository}.
 */
public interface RepasRepository extends JpaRepository<Repas, Long> {

    /**
     * Tous les repas, du plus récent au plus ancien.
     *
     * @return la liste des repas
     */
    List<Repas> findAllByOrderByDateHeureDesc();

    /**
     * Les repas pris entre deux instants, dans l'ordre chronologique.
     *
     * @param debut le premier instant inclus
     * @param fin   le dernier instant inclus
     * @return la liste des repas
     */
    List<Repas> findByDateHeureBetweenOrderByDateHeureAsc(LocalDateTime debut, LocalDateTime fin);
}
