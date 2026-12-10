package fr.epita.team.itadaki.service.impl;

import fr.epita.team.itadaki.dto.AlimentIa;
import fr.epita.team.itadaki.dto.AnalyseIa;
import fr.epita.team.itadaki.dto.BilanJourDto;
import fr.epita.team.itadaki.dto.CorrectionRequest;
import fr.epita.team.itadaki.dto.JournalDto;
import fr.epita.team.itadaki.dto.RepasDto;
import fr.epita.team.itadaki.dto.StatistiquesDto;
import fr.epita.team.itadaki.exception.AnalyseImpossibleException;
import fr.epita.team.itadaki.exception.PhotoInvalideException;
import fr.epita.team.itadaki.exception.RepasIntrouvableException;
import fr.epita.team.itadaki.model.Analyse;
import fr.epita.team.itadaki.model.Appreciation;
import fr.epita.team.itadaki.model.Moment;
import fr.epita.team.itadaki.model.Photo;
import fr.epita.team.itadaki.model.Repas;
import fr.epita.team.itadaki.repository.RepasRepository;
import fr.epita.team.itadaki.service.AnalyseIaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Tests unitaires de {@link RepasServiceImpl}, le cœur de l'application.
 * <p>
 * La base ({@link RepasRepository}) et l'IA ({@link AnalyseIaService}) sont remplacées
 * par des mocks Mockito : aucun appel à Groq, aucune base de données. On vérifie
 * uniquement la logique du service : calculs nutritionnels, bornes, gestion des
 * photos, erreurs, journal et statistiques.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("RepasServiceImpl")
class RepasServiceImplTest {

    @Mock
    private RepasRepository repasRepository;

    @Mock
    private AnalyseIaService analyseIaService;

    @InjectMocks
    private RepasServiceImpl service;

    /** Une vraie petite image PNG, lisible par ImageIO. */
    private MockMultipartFile photoPng;

    /**
     * Prépare une photo valide avant chaque test.
     *
     * @throws IOException si l'image ne peut pas être créée
     */
    @BeforeEach
    void preparerPhoto() throws IOException {
        photoPng = new MockMultipartFile("photo", "plat.png", "image/png", image(200, 100, "png"));
    }

    // ------------------------------------------------------------------
    // Analyse d'une photo et calculs nutritionnels
    // ------------------------------------------------------------------

    /** Tests de {@link RepasServiceImpl#analyserPhoto}. */
    @Nested
    @DisplayName("analyserPhoto")
    class AnalyserPhoto {

        /**
         * Les totaux du repas sont calculés en Java à partir des grammes et des
         * valeurs pour 100 g : {@code valeur × grammes / 100}, arrondi à 0,1.
         */
        @Test
        @DisplayName("calcule les calories et les macros à partir des valeurs pour 100 g")
        void calculeLesTotaux() {
            // 150 g de riz et 120 g de poulet
            AlimentIa riz = aliment("Riz", 150, 130, 28, 0.3, 2.6, 0.4);
            AlimentIa poulet = aliment("Poulet", 120, 165, 0, 3.6, 31, 0);
            quandLIaRepond(plat("Poulet au riz", Appreciation.BON, riz, poulet));
            quandOnEnregistreRenvoyerLeRepas();

            RepasDto repas = service.analyserPhoto(photoPng, Moment.DEJEUNER);

            // Riz : 130 × 150 / 100 = 195 kcal ; poulet : 165 × 120 / 100 = 198 kcal
            assertThat(repas.calories()).isEqualTo(393.0);
            // 28 × 1,5 + 0 × 1,2 = 42
            assertThat(repas.glucides()).isEqualTo(42.0);
            // 0,3 × 1,5 + 3,6 × 1,2 = 0,45 + 4,32 = 4,77 → arrondi à 4,8
            assertThat(repas.lipides()).isEqualTo(4.8);
            // 2,6 × 1,5 + 31 × 1,2 = 3,9 + 37,2 = 41,1
            assertThat(repas.proteines()).isEqualTo(41.1);
            // 0,4 × 1,5 = 0,6
            assertThat(repas.fibres()).isEqualTo(0.6);

            // Chaque aliment garde ses propres calories, pour les étiquettes
            assertThat(repas.aliments()).extracting("nom", "quantiteGrammes", "calories")
                    .containsExactly(
                            org.assertj.core.groups.Tuple.tuple("Riz", 150.0, 195.0),
                            org.assertj.core.groups.Tuple.tuple("Poulet", 120.0, 198.0));

            assertThat(repas.nomPlat()).isEqualTo("Poulet au riz");
            assertThat(repas.moment()).isEqualTo(Moment.DEJEUNER);
            assertThat(repas.appreciation()).isEqualTo(Appreciation.BON);
            assertThat(repas.corrigeManuellement()).isFalse();
        }

        /** La première analyse est gardée dans l'historique, sans indication. */
        @Test
        @DisplayName("enregistre la première analyse dans l'historique")
        void enregistreLaPremiereAnalyse() {
            quandLIaRepond(plat("Salade", Appreciation.EXCELLENT, aliment("Salade", 100, 15, 2, 0.2, 1.4, 1.3)));
            quandOnEnregistreRenvoyerLeRepas();

            RepasDto repas = service.analyserPhoto(photoPng, Moment.DINER);

            assertThat(repas.analyses()).hasSize(1);
            assertThat(repas.analyses().getFirst().numero()).isEqualTo(1);
            assertThat(repas.analyses().getFirst().indications()).isNull();
            assertThat(repas.analyses().getFirst().calories()).isEqualTo(15.0);
            verify(repasRepository).save(any(Repas.class));
        }

        /**
         * Les valeurs aberrantes de l'IA sont bornées : quantité entre 0 et 2000 g,
         * valeur pour 100 g entre 0 et 900, position des étiquettes entre 5 et 95 %.
         */
        @Test
        @DisplayName("borne les valeurs aberrantes renvoyées par l'IA")
        void borneLesValeursAberrantes() {
            // 5 kg à 2000 kcal/100 g, placé hors de la photo
            AlimentIa enorme = new AlimentIa("Énorme", "🍰", 5000, 2000, 0, 0, 0, 0, -10, 150);
            // Une quantité négative ne doit pas retirer de calories
            AlimentIa negatif = new AlimentIa("Négatif", "🥕", -50, 100, 0, 0, 0, 0, 50, 50);
            quandLIaRepond(plat("Gâteau", Appreciation.A_LIMITER, enorme, negatif));
            quandOnEnregistreRenvoyerLeRepas();

            RepasDto repas = service.analyserPhoto(photoPng, Moment.COLLATION);

            // 900 kcal/100 g × 2000 g / 100 = 18 000 kcal ; l'aliment négatif compte pour 0
            assertThat(repas.calories()).isEqualTo(18000.0);
            assertThat(repas.aliments().get(0).calories()).isEqualTo(18000.0);
            assertThat(repas.aliments().get(1).calories()).isEqualTo(0.0);
            // Les étiquettes restent dans l'image
            assertThat(repas.aliments().get(0).positionX()).isEqualTo(5.0);
            assertThat(repas.aliments().get(0).positionY()).isEqualTo(95.0);
        }

        /** Sans moment choisi, il est déduit de l'heure du repas. */
        @Test
        @DisplayName("devine le moment depuis l'heure quand il n'est pas fourni")
        void devineLeMoment() {
            quandLIaRepond(plat("Pomme", Appreciation.EXCELLENT, aliment("Pomme", 150, 52, 14, 0.2, 0.3, 2.4)));
            quandOnEnregistreRenvoyerLeRepas();

            RepasDto repas = service.analyserPhoto(photoPng, null);

            assertThat(repas.moment()).isEqualTo(Moment.depuisHeure(repas.dateHeure().toLocalTime()));
        }

        /** Des champs manquants dans la réponse de l'IA ne font pas planter le service. */
        @Test
        @DisplayName("utilise des valeurs par défaut si l'IA oublie des champs")
        void valeursParDefaut() {
            quandLIaRepond(new AnalyseIa(true, "Plat mystère", null, null, null, null));
            quandOnEnregistreRenvoyerLeRepas();

            RepasDto repas = service.analyserPhoto(photoPng, Moment.DINER);

            assertThat(repas.aliments()).isEmpty();
            assertThat(repas.calories()).isZero();
            assertThat(repas.appreciation()).isEqualTo(Appreciation.MOYEN);
        }

        /** Si l'IA dit que la photo ne montre pas de plat, rien n'est enregistré. */
        @Test
        @DisplayName("refuse une photo qui ne montre pas de plat")
        void refuseSiCeNEstPasUnPlat() {
            quandLIaRepond(new AnalyseIa(false, "", "", List.of(), Appreciation.MOYEN, ""));

            assertThatThrownBy(() -> service.analyserPhoto(photoPng, Moment.DINER))
                    .isInstanceOf(AnalyseImpossibleException.class)
                    .hasMessageContaining("Je ne vois pas de plat");
            verify(repasRepository, never()).save(any());
        }

        /** Une réponse vide de l'IA est aussi refusée. */
        @Test
        @DisplayName("refuse une réponse vide de l'IA")
        void refuseUneReponseVide() {
            quandLIaRepond(null);

            assertThatThrownBy(() -> service.analyserPhoto(photoPng, Moment.DINER))
                    .isInstanceOf(AnalyseImpossibleException.class);
            verify(repasRepository, never()).save(any());
        }
    }

    // ------------------------------------------------------------------
    // Vérification et préparation de la photo
    // ------------------------------------------------------------------

    /** Tests de la vérification de la photo envoyée. */
    @Nested
    @DisplayName("vérification de la photo")
    class VerificationPhoto {

        /** Un fichier vide est refusé avant même d'appeler l'IA. */
        @Test
        @DisplayName("refuse un fichier vide")
        void refuseFichierVide() {
            MockMultipartFile vide = new MockMultipartFile("photo", "vide.jpg", "image/jpeg", new byte[0]);

            assertThatThrownBy(() -> service.analyserPhoto(vide, null))
                    .isInstanceOf(PhotoInvalideException.class)
                    .hasMessage("Aucune photo reçue.");
            verifyNoInteractions(analyseIaService);
        }

        /** Une absence de fichier est refusée. */
        @Test
        @DisplayName("refuse une absence de fichier")
        void refuseAucunFichier() {
            assertThatThrownBy(() -> service.analyserPhoto(null, null))
                    .isInstanceOf(PhotoInvalideException.class);
            verifyNoInteractions(analyseIaService);
        }

        /** Un fichier qui n'est pas une image est refusé. */
        @Test
        @DisplayName("refuse un fichier qui n'est pas une image")
        void refusePasUneImage() {
            MockMultipartFile texte = new MockMultipartFile("photo", "notes.txt", "text/plain", "bonjour".getBytes());

            assertThatThrownBy(() -> service.analyserPhoto(texte, null))
                    .isInstanceOf(PhotoInvalideException.class)
                    .hasMessage("Le fichier envoyé n'est pas une image.");
            verifyNoInteractions(analyseIaService);
        }

        /** Un format d'image illisible et non pris en charge est refusé. */
        @Test
        @DisplayName("refuse un format d'image non pris en charge")
        void refuseFormatInconnu() {
            MockMultipartFile gif = new MockMultipartFile("photo", "x.heic", "image/heic", new byte[]{1, 2, 3, 4});

            assertThatThrownBy(() -> service.analyserPhoto(gif, null))
                    .isInstanceOf(PhotoInvalideException.class)
                    .hasMessageContaining("Format d'image non pris en charge");
            verifyNoInteractions(analyseIaService);
        }

        /**
         * Une grande photo est réduite à 1280 px sur son plus grand côté et
         * convertie en JPEG avant d'être envoyée à l'IA.
         *
         * @throws IOException si l'image ne peut pas être créée ou relue
         */
        @Test
        @DisplayName("réduit une grande photo à 1280 px en JPEG avant l'envoi à l'IA")
        void reduitLaPhoto() throws IOException {
            MockMultipartFile grande = new MockMultipartFile("photo", "grande.png", "image/png", image(3000, 1500, "png"));
            quandLIaRepond(plat("Pâtes", Appreciation.BON, aliment("Pâtes", 200, 150, 30, 1, 5, 2)));
            quandOnEnregistreRenvoyerLeRepas();

            service.analyserPhoto(grande, Moment.DINER);

            ArgumentCaptor<byte[]> envoye = ArgumentCaptor.forClass(byte[].class);
            verify(analyseIaService).analyser(envoye.capture(), eq("image/jpeg"));
            BufferedImage reduite = ImageIO.read(new ByteArrayInputStream(envoye.getValue()));
            assertThat(reduite.getWidth()).isEqualTo(1280);
            assertThat(reduite.getHeight()).isEqualTo(640);
        }

        /**
         * Une petite photo n'est pas agrandie.
         *
         * @throws IOException si l'image ne peut pas être relue
         */
        @Test
        @DisplayName("n'agrandit pas une petite photo")
        void nAgranditPas() throws IOException {
            quandLIaRepond(plat("Pâtes", Appreciation.BON, aliment("Pâtes", 200, 150, 30, 1, 5, 2)));
            quandOnEnregistreRenvoyerLeRepas();

            service.analyserPhoto(photoPng, Moment.DINER);

            ArgumentCaptor<byte[]> envoye = ArgumentCaptor.forClass(byte[].class);
            verify(analyseIaService).analyser(envoye.capture(), anyString());
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(envoye.getValue()));
            assertThat(image.getWidth()).isEqualTo(200);
            assertThat(image.getHeight()).isEqualTo(100);
        }
    }

    // ------------------------------------------------------------------
    // Réanalyse, correction, moment, suppression
    // ------------------------------------------------------------------

    /** Tests des modifications d'un repas existant. */
    @Nested
    @DisplayName("modification d'un repas")
    class Modification {

        /**
         * « Ce n'est pas ça » : une nouvelle analyse est ajoutée à l'historique
         * avec l'indication de l'utilisateur, et les totaux sont recalculés.
         */
        @Test
        @DisplayName("réanalyse : ajoute une analyse et recalcule les totaux")
        void reanalyse() {
            Repas repas = repasExistant(1L, "Tajine", 500);
            repas.setCorrigeManuellement(true);
            when(repasRepository.findById(1L)).thenReturn(Optional.of(repas));
            AnalyseIa couscous = plat("Couscous", Appreciation.BON, aliment("Semoule", 200, 112, 23, 0.2, 3.8, 1.4));
            when(analyseIaService.reanalyser(any(), anyString(), eq(repas), eq("c'est un couscous"))).thenReturn(couscous);

            RepasDto resultat = service.reanalyser(1L, "c'est un couscous");

            assertThat(resultat.nomPlat()).isEqualTo("Couscous");
            assertThat(resultat.calories()).isEqualTo(224.0); // 112 × 200 / 100
            assertThat(resultat.analyses()).hasSize(2);
            assertThat(resultat.analyses().get(1).numero()).isEqualTo(2);
            assertThat(resultat.analyses().get(1).indications()).isEqualTo("c'est un couscous");
            // Une nouvelle analyse remplace la correction manuelle
            assertThat(resultat.corrigeManuellement()).isFalse();
        }

        /** Une correction manuelle remplace les valeurs, sans recalcul. */
        @Test
        @DisplayName("corrige : remplace le nom et les valeurs, et marque le repas comme corrigé")
        void corrige() {
            Repas repas = repasExistant(2L, "Tajine", 500);
            repas.setMoment(Moment.COLLATION);
            when(repasRepository.findById(2L)).thenReturn(Optional.of(repas));

            RepasDto resultat = service.corriger(2L,
                    new CorrectionRequest("  Couscous royal  ", Moment.DEJEUNER, 850.0, 90.0, 30.0, 45.0, 8.0));

            assertThat(resultat.nomPlat()).isEqualTo("Couscous royal");
            assertThat(resultat.moment()).isEqualTo(Moment.DEJEUNER);
            assertThat(resultat.calories()).isEqualTo(850.0);
            assertThat(resultat.glucides()).isEqualTo(90.0);
            assertThat(resultat.lipides()).isEqualTo(30.0);
            assertThat(resultat.proteines()).isEqualTo(45.0);
            assertThat(resultat.fibres()).isEqualTo(8.0);
            assertThat(resultat.corrigeManuellement()).isTrue();
        }

        /** Sans moment dans la correction, l'ancien moment est gardé. */
        @Test
        @DisplayName("corrige : garde le moment s'il n'est pas fourni")
        void corrigeSansMoment() {
            Repas repas = repasExistant(2L, "Tajine", 500);
            repas.setMoment(Moment.DINER);
            when(repasRepository.findById(2L)).thenReturn(Optional.of(repas));

            RepasDto resultat = service.corriger(2L, new CorrectionRequest("Tajine", null, 400.0, 0.0, 0.0, 0.0, 0.0));

            assertThat(resultat.moment()).isEqualTo(Moment.DINER);
        }

        /** Le moment d'un repas peut être changé seul. */
        @Test
        @DisplayName("change le moment d'un repas")
        void changeLeMoment() {
            Repas repas = repasExistant(3L, "Couscous", 800);
            repas.setMoment(Moment.COLLATION);
            when(repasRepository.findById(3L)).thenReturn(Optional.of(repas));

            assertThat(service.changerMoment(3L, Moment.DEJEUNER).moment()).isEqualTo(Moment.DEJEUNER);
        }

        /** La suppression passe par le repository. */
        @Test
        @DisplayName("supprime un repas existant")
        void supprime() {
            Repas repas = repasExistant(4L, "Soupe", 200);
            when(repasRepository.findById(4L)).thenReturn(Optional.of(repas));

            service.supprimer(4L);

            verify(repasRepository).delete(repas);
        }

        /** Un identifiant inconnu donne une {@link RepasIntrouvableException}. */
        @Test
        @DisplayName("signale un repas introuvable")
        void repasIntrouvable() {
            when(repasRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.trouver(99L))
                    .isInstanceOf(RepasIntrouvableException.class)
                    .hasMessageContaining("99");
            assertThatThrownBy(() -> service.supprimer(99L)).isInstanceOf(RepasIntrouvableException.class);
            assertThatThrownBy(() -> service.reanalyser(99L, "x")).isInstanceOf(RepasIntrouvableException.class);
            verify(repasRepository, never()).delete(any());
            verifyNoInteractions(analyseIaService);
        }

        /** Le DTO donne l'adresse de la photo plutôt que ses octets. */
        @Test
        @DisplayName("donne l'adresse de la photo dans le DTO")
        void adresseDeLaPhoto() {
            when(repasRepository.findById(5L)).thenReturn(Optional.of(repasExistant(5L, "Pizza", 700)));

            assertThat(service.trouver(5L).photoUrl()).isEqualTo("/api/repas/5/photo");
        }
    }

    // ------------------------------------------------------------------
    // Journal, calendrier et statistiques
    // ------------------------------------------------------------------

    /** Tests du suivi : journal, calendrier, statistiques. */
    @Nested
    @DisplayName("suivi de la consommation")
    class Suivi {

        /** Le bilan du jour est la somme des repas du jour. */
        @Test
        @DisplayName("journal : additionne les repas de la journée")
        void journal() {
            LocalDate jour = LocalDate.of(2026, 12, 7);
            Repas midi = repasLe(jour.atTime(12, 30), 650.5, 80, 20, 30, 5);
            Repas soir = repasLe(jour.atTime(20, 0), 400.2, 40, 15, 25, 3);
            when(repasRepository.findByDateHeureBetweenOrderByDateHeureAsc(any(), any())).thenReturn(List.of(midi, soir));

            JournalDto journal = service.journal(jour);

            assertThat(journal.bilan().calories()).isEqualTo(1050.7);
            assertThat(journal.bilan().glucides()).isEqualTo(120.0);
            assertThat(journal.bilan().nombreRepas()).isEqualTo(2);
            assertThat(journal.repas()).hasSize(2);
            // La recherche couvre toute la journée, de 0 h à 23 h 59 59,999…
            verify(repasRepository).findByDateHeureBetweenOrderByDateHeureAsc(
                    jour.atStartOfDay(), jour.plusDays(1).atStartOfDay().minusNanos(1));
        }

        /** Une journée sans repas donne un bilan à zéro. */
        @Test
        @DisplayName("journal : une journée vide donne un bilan à zéro")
        void journalVide() {
            when(repasRepository.findByDateHeureBetweenOrderByDateHeureAsc(any(), any())).thenReturn(List.of());

            JournalDto journal = service.journal(LocalDate.of(2026, 1, 1));

            assertThat(journal.bilan().calories()).isZero();
            assertThat(journal.bilan().nombreRepas()).isZero();
            assertThat(journal.repas()).isEmpty();
        }

        /** Le calendrier a une entrée par jour du mois. */
        @Test
        @DisplayName("calendrier : un bilan pour chaque jour du mois")
        void calendrier() {
            Repas repas = repasLe(LocalDateTime.of(2026, 2, 14, 20, 0), 900, 0, 0, 0, 0);
            when(repasRepository.findByDateHeureBetweenOrderByDateHeureAsc(any(), any())).thenReturn(List.of(repas));

            List<BilanJourDto> jours = service.calendrier(YearMonth.of(2026, 2));

            assertThat(jours).hasSize(28);
            assertThat(jours.getFirst().date()).isEqualTo(LocalDate.of(2026, 2, 1));
            assertThat(jours.getLast().date()).isEqualTo(LocalDate.of(2026, 2, 28));
            assertThat(jours.get(13).calories()).isEqualTo(900.0);
            assertThat(jours.get(13).nombreRepas()).isEqualTo(1);
            assertThat(jours.get(12).nombreRepas()).isZero();
        }

        /**
         * La moyenne n'est faite que sur les jours où il y a au moins un repas :
         * un jour vide ne compte pas comme 0 kcal.
         */
        @Test
        @DisplayName("statistiques : moyenne seulement sur les jours avec des repas")
        void statistiques() {
            LocalDate aujourdhui = LocalDate.now();
            Repas matin = repasLe(aujourdhui.atTime(8, 0), 1000, 100, 30, 50, 10);
            Repas soir = repasLe(aujourdhui.atTime(19, 0), 500, 50, 20, 30, 5);
            Repas avantHier = repasLe(aujourdhui.minusDays(2).atTime(12, 0), 900, 90, 40, 20, 3);
            when(repasRepository.findByDateHeureBetweenOrderByDateHeureAsc(any(), any()))
                    .thenReturn(List.of(avantHier, matin, soir));

            StatistiquesDto stats = service.statistiques(7);

            assertThat(stats.jours()).hasSize(7);
            assertThat(stats.jours().getLast().date()).isEqualTo(aujourdhui);
            // (1500 + 900) / 2 jours remplis = 1200, et non 2400 / 7
            assertThat(stats.moyenneCalories()).isEqualTo(1200.0);
            assertThat(stats.moyenneGlucides()).isEqualTo(120.0);
            assertThat(stats.moyenneLipides()).isEqualTo(45.0);
            assertThat(stats.moyenneProteines()).isEqualTo(50.0);
            assertThat(stats.moyenneFibres()).isCloseTo(9.0, within(0.01));
            assertThat(stats.totalRepas()).isEqualTo(3);
        }

        /** Sans aucun repas, les moyennes valent 0 (pas de division par zéro). */
        @Test
        @DisplayName("statistiques : moyennes à zéro sans aucun repas")
        void statistiquesVides() {
            when(repasRepository.findByDateHeureBetweenOrderByDateHeureAsc(any(), any())).thenReturn(List.of());

            StatistiquesDto stats = service.statistiques(30);

            assertThat(stats.jours()).hasSize(30);
            assertThat(stats.moyenneCalories()).isZero();
            assertThat(stats.totalRepas()).isZero();
        }

        /** La période demandée est bornée entre 1 et 365 jours. */
        @Test
        @DisplayName("statistiques : la période est bornée entre 1 et 365 jours")
        void periodeBornee() {
            when(repasRepository.findByDateHeureBetweenOrderByDateHeureAsc(any(), any())).thenReturn(List.of());

            assertThat(service.statistiques(0).jours()).hasSize(1);
            assertThat(service.statistiques(-5).jours()).hasSize(1);
            assertThat(service.statistiques(1000).jours()).hasSize(365);
        }
    }

    // ------------------------------------------------------------------
    // Outils de test
    // ------------------------------------------------------------------

    /**
     * Configure la fausse IA pour qu'elle renvoie ce résultat.
     *
     * @param resultat la réponse simulée de l'IA
     */
    private void quandLIaRepond(AnalyseIa resultat) {
        when(analyseIaService.analyser(any(), anyString())).thenReturn(resultat);
    }

    /** Configure le faux repository pour qu'il renvoie le repas enregistré. */
    private void quandOnEnregistreRenvoyerLeRepas() {
        when(repasRepository.save(any(Repas.class))).thenAnswer(appel -> appel.getArgument(0));
    }

    /**
     * Crée un aliment tel que l'IA le renverrait, placé au centre de la photo.
     *
     * @param nom       le nom de l'aliment
     * @param grammes   la quantité estimée
     * @param kcal      les calories pour 100 g
     * @param glucides  les glucides pour 100 g
     * @param lipides   les lipides pour 100 g
     * @param proteines les protéines pour 100 g
     * @param fibres    les fibres pour 100 g
     * @return l'aliment
     */
    private static AlimentIa aliment(String nom, double grammes, double kcal, double glucides,
                                     double lipides, double proteines, double fibres) {
        return new AlimentIa(nom, "🍽️", grammes, kcal, glucides, lipides, proteines, fibres, 50, 50);
    }

    /**
     * Crée une réponse de l'IA pour un plat reconnu.
     *
     * @param nom          le nom du plat
     * @param appreciation l'appréciation
     * @param aliments     les aliments du plat
     * @return la réponse simulée
     */
    private static AnalyseIa plat(String nom, Appreciation appreciation, AlimentIa... aliments) {
        return new AnalyseIa(true, nom, "Description de " + nom, List.of(aliments), appreciation, "Un conseil");
    }

    /**
     * Crée un repas déjà enregistré, avec une photo et une première analyse.
     *
     * @param id       son identifiant
     * @param nom      le nom du plat
     * @param calories ses calories
     * @return le repas
     */
    private static Repas repasExistant(Long id, String nom, double calories) {
        Repas repas = repasLe(LocalDateTime.of(2026, 12, 7, 16, 26), calories, 0, 0, 0, 0);
        repas.setId(id);
        repas.setNomPlat(nom);
        Analyse premiere = new Analyse();
        premiere.setNomPlat(nom);
        premiere.setCalories(calories);
        repas.ajouterAnalyse(premiere);
        return repas;
    }

    /**
     * Crée un repas à une date donnée avec ses totaux.
     *
     * @param dateHeure la date et l'heure du repas
     * @param calories  les calories
     * @param glucides  les glucides
     * @param lipides   les lipides
     * @param proteines les protéines
     * @param fibres    les fibres
     * @return le repas
     */
    private static Repas repasLe(LocalDateTime dateHeure, double calories, double glucides,
                                 double lipides, double proteines, double fibres) {
        Repas repas = new Repas();
        repas.setDateHeure(dateHeure);
        repas.setMoment(Moment.depuisHeure(dateHeure.toLocalTime()));
        repas.setPhoto(new Photo(new byte[]{1}, "image/jpeg"));
        repas.setCalories(calories);
        repas.setGlucides(glucides);
        repas.setLipides(lipides);
        repas.setProteines(proteines);
        repas.setFibres(fibres);
        repas.setAppreciation(Appreciation.BON);
        return repas;
    }

    /**
     * Crée une vraie image en mémoire.
     *
     * @param largeur la largeur en pixels
     * @param hauteur la hauteur en pixels
     * @param format  le format ({@code png} ou {@code jpg})
     * @return les octets de l'image
     * @throws IOException si l'écriture échoue
     */
    private static byte[] image(int largeur, int hauteur, String format) throws IOException {
        BufferedImage image = new BufferedImage(largeur, hauteur, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        ImageIO.write(image, format, sortie);
        return sortie.toByteArray();
    }
}
