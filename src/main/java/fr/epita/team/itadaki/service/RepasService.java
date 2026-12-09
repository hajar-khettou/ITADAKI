package fr.epita.team.itadaki.service;

import fr.epita.team.itadaki.dto.BilanJourDto;
import fr.epita.team.itadaki.dto.CorrectionRequest;
import fr.epita.team.itadaki.dto.JournalDto;
import fr.epita.team.itadaki.dto.RepasDto;
import fr.epita.team.itadaki.dto.StatistiquesDto;
import fr.epita.team.itadaki.model.Moment;
import fr.epita.team.itadaki.model.Photo;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Logique métier des repas : analyse, correction, consultation et bilans.
 * <p>
 * Les contrôleurs ne dépendent que de cette interface ; l'implémentation est
 * {@link fr.epita.team.itadaki.service.impl.RepasServiceImpl}.
 */
public interface RepasService {

    /**
     * Analyse la photo d'un plat avec l'IA et enregistre un nouveau repas.
     *
     * @param photo  la photo envoyée par l'utilisateur
     * @param moment le moment du repas, ou {@code null} pour le déduire de l'heure
     * @return le repas créé
     * @throws fr.epita.team.itadaki.exception.PhotoInvalideException     si la photo est absente ou illisible
     * @throws fr.epita.team.itadaki.exception.AnalyseImpossibleException si aucun plat n'est reconnu
     */
    RepasDto analyserPhoto(MultipartFile photo, Moment moment);

    /**
     * Refait l'analyse d'un repas en tenant compte des indications de l'utilisateur.
     *
     * @param id          l'identifiant du repas
     * @param indications ce que l'utilisateur explique à l'IA
     * @return le repas mis à jour
     * @throws fr.epita.team.itadaki.exception.RepasIntrouvableException  si le repas n'existe pas
     * @throws fr.epita.team.itadaki.exception.AnalyseImpossibleException si l'analyse échoue
     */
    RepasDto reanalyser(Long id, String indications);

    /**
     * Remplace à la main le nom, le moment, les calories et les macronutriments d'un repas.
     *
     * @param id         l'identifiant du repas
     * @param correction les nouvelles valeurs
     * @return le repas corrigé
     * @throws fr.epita.team.itadaki.exception.RepasIntrouvableException si le repas n'existe pas
     */
    RepasDto corriger(Long id, CorrectionRequest correction);

    /**
     * Change le moment d'un repas.
     *
     * @param id     l'identifiant du repas
     * @param moment le nouveau moment
     * @return le repas modifié
     * @throws fr.epita.team.itadaki.exception.RepasIntrouvableException si le repas n'existe pas
     */
    RepasDto changerMoment(Long id, Moment moment);

    /**
     * Calcule le bilan de chaque jour d'un mois.
     *
     * @param mois le mois voulu
     * @return un bilan par jour, y compris les jours sans repas
     */
    List<BilanJourDto> calendrier(YearMonth mois);

    /**
     * Renvoie un repas.
     *
     * @param id l'identifiant du repas
     * @return le repas
     * @throws fr.epita.team.itadaki.exception.RepasIntrouvableException si le repas n'existe pas
     */
    RepasDto trouver(Long id);

    /**
     * Renvoie tous les repas, du plus récent au plus ancien.
     *
     * @return la liste des repas
     */
    List<RepasDto> historique();

    /**
     * Renvoie la photo d'un repas.
     *
     * @param id l'identifiant du repas
     * @return la photo
     * @throws fr.epita.team.itadaki.exception.RepasIntrouvableException si le repas n'existe pas
     */
    Photo photo(Long id);

    /**
     * Supprime un repas, avec sa photo et ses analyses.
     *
     * @param id l'identifiant du repas
     * @throws fr.epita.team.itadaki.exception.RepasIntrouvableException si le repas n'existe pas
     */
    void supprimer(Long id);

    /**
     * Renvoie les repas d'une journée et leur total.
     *
     * @param date le jour voulu
     * @return le journal du jour
     */
    JournalDto journal(LocalDate date);

    /**
     * Calcule l'évolution de la consommation sur les derniers jours, aujourd'hui compris.
     *
     * @param jours le nombre de jours, ramené entre 1 et 365
     * @return le bilan de chaque jour et les moyennes sur les jours qui contiennent des repas
     */
    StatistiquesDto statistiques(int jours);
}
