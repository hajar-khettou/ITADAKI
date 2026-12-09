package fr.epita.team.itadaki.service.impl;

import fr.epita.team.itadaki.dto.AlimentDto;
import fr.epita.team.itadaki.dto.AlimentIa;
import fr.epita.team.itadaki.dto.AnalyseDto;
import fr.epita.team.itadaki.dto.AnalyseIa;
import fr.epita.team.itadaki.dto.BilanJourDto;
import fr.epita.team.itadaki.dto.CorrectionRequest;
import fr.epita.team.itadaki.dto.JournalDto;
import fr.epita.team.itadaki.dto.RepasDto;
import fr.epita.team.itadaki.dto.StatistiquesDto;
import fr.epita.team.itadaki.exception.AnalyseImpossibleException;
import fr.epita.team.itadaki.exception.PhotoInvalideException;
import fr.epita.team.itadaki.exception.RepasIntrouvableException;
import fr.epita.team.itadaki.model.Aliment;
import fr.epita.team.itadaki.model.Analyse;
import fr.epita.team.itadaki.model.Appreciation;
import fr.epita.team.itadaki.model.Moment;
import fr.epita.team.itadaki.model.Photo;
import fr.epita.team.itadaki.model.Repas;
import fr.epita.team.itadaki.repository.RepasRepository;
import fr.epita.team.itadaki.service.AnalyseIaService;
import fr.epita.team.itadaki.service.RepasService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;

/**
 * Implémentation de {@link RepasService}.
 * <p>
 * C'est ici que sont faits les calculs : l'IA donne, pour chaque aliment, sa quantité
 * et ses valeurs pour 100 g, et ce service en déduit les calories et macronutriments
 * de chaque aliment puis du plat. Il prépare aussi les photos (vérification et
 * redimensionnement) et calcule les bilans du journal, du calendrier et des statistiques.
 */
@Service
@RequiredArgsConstructor
public class RepasServiceImpl implements RepasService {

    /** Plus grand côté d'une photo enregistrée, en pixels. */
    private static final int TAILLE_MAX = 1280;

    /** Accès aux repas en base. */
    private final RepasRepository repasRepository;

    /** Service qui interroge le modèle d'IA. */
    private final AnalyseIaService analyseIaService;

    /**
     * {@inheritDoc}
     * <p>
     * La photo est vérifiée et redimensionnée, puis envoyée à l'IA. Si l'IA reconnaît un plat,
     * le repas est créé avec ses totaux calculés et sa première analyse.
     */
    @Override
    @Transactional
    public RepasDto analyserPhoto(MultipartFile fichier, Moment moment) {
        PhotoPreparee photo = preparer(fichier);
        AnalyseIa resultat = analyseIaService.analyser(photo.contenu(), photo.type());
        verifierPlat(resultat);

        LocalDateTime maintenant = LocalDateTime.now();
        Repas repas = new Repas();
        repas.setPhoto(new Photo(photo.contenu(), photo.type()));
        repas.setDateHeure(maintenant);
        repas.setMoment(moment != null ? moment : Moment.depuisHeure(maintenant.toLocalTime()));
        appliquer(repas, resultat, null);
        return versDto(repasRepository.save(repas));
    }

    /**
     * {@inheritDoc}
     * <p>
     * La nouvelle analyse remplace les valeurs du repas et s'ajoute à son historique.
     * Le repas n'est plus marqué comme corrigé à la main.
     */
    @Override
    @Transactional
    public RepasDto reanalyser(Long id, String indications) {
        Repas repas = charger(id);
        AnalyseIa resultat = analyseIaService.reanalyser(repas.getPhoto().getContenu(), repas.getPhoto().getType(), repas, indications);
        verifierPlat(resultat);
        appliquer(repas, resultat, indications);
        repas.setCorrigeManuellement(false);
        return versDto(repas);
    }

    /**
     * {@inheritDoc}
     * <p>
     * Les aliments ne sont pas modifiés ; le repas est marqué comme corrigé à la main.
     */
    @Override
    @Transactional
    public RepasDto corriger(Long id, CorrectionRequest correction) {
        Repas repas = charger(id);
        repas.setNomPlat(correction.nomPlat().trim());
        if (correction.moment() != null) {
            repas.setMoment(correction.moment());
        }
        repas.setCalories(correction.calories());
        repas.setGlucides(correction.glucides());
        repas.setLipides(correction.lipides());
        repas.setProteines(correction.proteines());
        repas.setFibres(correction.fibres());
        repas.setCorrigeManuellement(true);
        return versDto(repas);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public RepasDto changerMoment(Long id, Moment moment) {
        Repas repas = charger(id);
        repas.setMoment(moment);
        return versDto(repas);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public List<BilanJourDto> calendrier(YearMonth mois) {
        LocalDate debut = mois.atDay(1);
        LocalDate fin = mois.atEndOfMonth();
        Map<LocalDate, List<Repas>> parJour = repasDuJour(debut, fin).stream()
                .collect(Collectors.groupingBy(r -> r.getDateHeure().toLocalDate()));
        List<BilanJourDto> jours = new ArrayList<>();
        for (LocalDate jour = debut; !jour.isAfter(fin); jour = jour.plusDays(1)) {
            jours.add(bilan(jour, parJour.getOrDefault(jour, List.of())));
        }
        return jours;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public RepasDto trouver(Long id) {
        return versDto(charger(id));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public List<RepasDto> historique() {
        return repasRepository.findAllByOrderByDateHeureDesc().stream().map(this::versDto).toList();
    }

    /**
     * {@inheritDoc}
     * <p>
     * Renvoie une copie détachée de la photo, lisible après la fin de la transaction.
     */
    @Override
    @Transactional(readOnly = true)
    public Photo photo(Long id) {
        Photo photo = charger(id).getPhoto();
        return new Photo(photo.getId(), photo.getContenu(), photo.getType());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public void supprimer(Long id) {
        repasRepository.delete(charger(id));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public JournalDto journal(LocalDate date) {
        List<Repas> repas = repasDuJour(date, date);
        return new JournalDto(bilan(date, repas), repas.stream().map(this::versDto).toList());
    }

    /**
     * {@inheritDoc}
     * <p>
     * Les moyennes ne comptent que les jours qui contiennent au moins un repas.
     */
    @Override
    @Transactional(readOnly = true)
    public StatistiquesDto statistiques(int jours) {
        int periode = Math.clamp(jours, 1, 365);
        LocalDate fin = LocalDate.now();
        LocalDate debut = fin.minusDays(periode - 1L);
        Map<LocalDate, List<Repas>> parJour = repasDuJour(debut, fin).stream()
                .collect(Collectors.groupingBy(r -> r.getDateHeure().toLocalDate()));

        List<BilanJourDto> bilans = new ArrayList<>();
        for (LocalDate jour = debut; !jour.isAfter(fin); jour = jour.plusDays(1)) {
            bilans.add(bilan(jour, parJour.getOrDefault(jour, List.of())));
        }

        List<BilanJourDto> joursRemplis = bilans.stream().filter(b -> b.nombreRepas() > 0).toList();
        return new StatistiquesDto(
                bilans,
                moyenne(joursRemplis, BilanJourDto::calories),
                moyenne(joursRemplis, BilanJourDto::glucides),
                moyenne(joursRemplis, BilanJourDto::lipides),
                moyenne(joursRemplis, BilanJourDto::proteines),
                moyenne(joursRemplis, BilanJourDto::fibres),
                joursRemplis.stream().mapToInt(BilanJourDto::nombreRepas).sum());
    }

    /**
     * Charge les repas pris entre deux jours, de minuit au premier jour jusqu'à la fin du dernier.
     *
     * @param debut le premier jour
     * @param fin   le dernier jour
     * @return les repas, dans l'ordre chronologique
     */
    private List<Repas> repasDuJour(LocalDate debut, LocalDate fin) {
        return repasRepository.findByDateHeureBetweenOrderByDateHeureAsc(
                debut.atStartOfDay(), fin.plusDays(1).atStartOfDay().minusNanos(1));
    }

    /**
     * Additionne les valeurs des repas d'une journée.
     *
     * @param date  le jour
     * @param repas les repas de ce jour
     * @return le bilan du jour
     */
    private BilanJourDto bilan(LocalDate date, List<Repas> repas) {
        return new BilanJourDto(
                date,
                arrondir(repas.stream().mapToDouble(Repas::getCalories).sum()),
                arrondir(repas.stream().mapToDouble(Repas::getGlucides).sum()),
                arrondir(repas.stream().mapToDouble(Repas::getLipides).sum()),
                arrondir(repas.stream().mapToDouble(Repas::getProteines).sum()),
                arrondir(repas.stream().mapToDouble(Repas::getFibres).sum()),
                repas.size());
    }

    /**
     * Calcule la moyenne d'une valeur sur plusieurs jours.
     *
     * @param jours  les bilans des jours
     * @param valeur la valeur à moyenner (calories, glucides...)
     * @return la moyenne arrondie au dixième, ou 0 s'il n'y a aucun jour
     */
    private double moyenne(List<BilanJourDto> jours, ToDoubleFunction<BilanJourDto> valeur) {
        return arrondir(jours.stream().mapToDouble(valeur).average().orElse(0));
    }

    /**
     * Charge un repas ou lève une exception s'il n'existe pas.
     *
     * @param id l'identifiant du repas
     * @return le repas
     * @throws RepasIntrouvableException si le repas n'existe pas
     */
    private Repas charger(Long id) {
        return repasRepository.findById(id).orElseThrow(() -> new RepasIntrouvableException(id));
    }

    /**
     * Vérifie que l'IA a bien reconnu un plat sur la photo.
     *
     * @param resultat la réponse de l'IA
     * @throws AnalyseImpossibleException si la photo ne montre pas de nourriture
     */
    private void verifierPlat(AnalyseIa resultat) {
        if (resultat == null || !resultat.estUnPlat()) {
            throw new AnalyseImpossibleException("Je ne vois pas de plat sur cette photo. Essaie avec une photo de ton assiette.");
        }
    }

    /**
     * Copie le résultat de l'IA dans le repas et ajoute une analyse à son historique.
     * <p>
     * Les calories et macronutriments sont calculés ici, à partir des quantités et des
     * valeurs pour 100 g. Les positions des étiquettes sont gardées entre 5 et 95 %
     * pour rester visibles sur la photo.
     *
     * @param repas       le repas à remplir
     * @param resultat    la réponse de l'IA
     * @param indications les indications de l'utilisateur, ou {@code null} pour la première analyse
     */
    private void appliquer(Repas repas, AnalyseIa resultat, String indications) {
        List<AlimentIa> aliments = resultat.aliments() != null ? resultat.aliments() : List.of();
        Appreciation appreciation = resultat.appreciation() != null ? resultat.appreciation() : Appreciation.MOYEN;

        repas.setNomPlat(resultat.nomPlat());
        repas.setCalories(arrondir(somme(aliments, AlimentIa::caloriesPour100g)));
        repas.setGlucides(arrondir(somme(aliments, AlimentIa::glucidesPour100g)));
        repas.setLipides(arrondir(somme(aliments, AlimentIa::lipidesPour100g)));
        repas.setProteines(arrondir(somme(aliments, AlimentIa::proteinesPour100g)));
        repas.setFibres(arrondir(somme(aliments, AlimentIa::fibresPour100g)));
        repas.setAppreciation(appreciation);
        repas.setDescription(resultat.description());
        repas.setConseil(resultat.conseil());
        repas.getAliments().clear();
        aliments.forEach(a -> repas.getAliments().add(new Aliment(
                a.nom(),
                a.emoji(),
                arrondir(a.quantiteGrammes()),
                arrondir(pourPortion(a, AlimentIa::caloriesPour100g)),
                Math.clamp(a.positionX(), 5, 95),
                Math.clamp(a.positionY(), 5, 95))));

        Analyse analyse = new Analyse();
        analyse.setDateHeure(LocalDateTime.now());
        analyse.setIndications(indications);
        analyse.setNomPlat(repas.getNomPlat());
        analyse.setDescription(repas.getDescription());
        analyse.setAliments(aliments.stream().map(AlimentIa::nom).collect(Collectors.joining(", ")));
        analyse.setCalories(repas.getCalories());
        analyse.setGlucides(repas.getGlucides());
        analyse.setLipides(repas.getLipides());
        analyse.setProteines(repas.getProteines());
        analyse.setFibres(repas.getFibres());
        analyse.setAppreciation(appreciation);
        repas.ajouterAnalyse(analyse);
    }

    /**
     * Additionne une valeur nutritionnelle sur tous les aliments, pour leur quantité réelle.
     *
     * @param aliments       les aliments donnés par l'IA
     * @param valeurPour100g la valeur pour 100 g à additionner
     * @return le total pour le plat
     */
    private double somme(List<AlimentIa> aliments, ToDoubleFunction<AlimentIa> valeurPour100g) {
        return aliments.stream().mapToDouble(a -> pourPortion(a, valeurPour100g)).sum();
    }

    /**
     * Calcule une valeur nutritionnelle pour la quantité d'un aliment :
     * {@code valeur pour 100 g × quantité / 100}.
     * <p>
     * Les valeurs aberrantes de l'IA sont bornées : quantité entre 0 et 2000 g,
     * valeur pour 100 g entre 0 et 900.
     *
     * @param aliment        l'aliment
     * @param valeurPour100g la valeur pour 100 g
     * @return la valeur pour la portion
     */
    private double pourPortion(AlimentIa aliment, ToDoubleFunction<AlimentIa> valeurPour100g) {
        double quantite = Math.clamp(aliment.quantiteGrammes(), 0, 2000);
        double valeur = Math.clamp(valeurPour100g.applyAsDouble(aliment), 0, 900);
        return valeur * quantite / 100;
    }

    /**
     * Convertit un repas en objet renvoyé par l'API.
     *
     * @param repas le repas
     * @return le DTO, avec l'adresse de la photo, les aliments et les analyses
     */
    private RepasDto versDto(Repas repas) {
        return new RepasDto(
                repas.getId(),
                repas.getNomPlat(),
                repas.getMoment(),
                repas.getDateHeure(),
                "/api/repas/" + repas.getId() + "/photo",
                repas.getCalories(),
                repas.getGlucides(),
                repas.getLipides(),
                repas.getProteines(),
                repas.getFibres(),
                repas.getAppreciation(),
                repas.getDescription(),
                repas.getConseil(),
                repas.isCorrigeManuellement(),
                repas.getAliments().stream()
                        .map(a -> new AlimentDto(a.getNom(), a.getEmoji(), a.getQuantiteGrammes(), a.getCalories(), a.getPositionX(), a.getPositionY()))
                        .toList(),
                repas.getAnalyses().stream()
                        .map(a -> new AnalyseDto(a.getId(), a.getNumero(), a.getDateHeure(), a.getIndications(), a.getNomPlat(), a.getDescription(),
                                a.getAliments(), a.getCalories(), a.getGlucides(), a.getLipides(), a.getProteines(), a.getFibres(),
                                a.getAppreciation()))
                        .toList());
    }

    /**
     * Vérifie la photo reçue et la prépare pour l'IA et la base.
     * <p>
     * Les images que Java sait lire sont redimensionnées en JPEG. Les WebP que Java
     * ne sait pas décoder sont gardés tels quels.
     *
     * @param fichier le fichier envoyé
     * @return la photo prête à être analysée et enregistrée
     * @throws PhotoInvalideException si le fichier est absent, n'est pas une image ou est illisible
     */
    private PhotoPreparee preparer(MultipartFile fichier) {
        if (fichier == null || fichier.isEmpty()) {
            throw new PhotoInvalideException("Aucune photo reçue.");
        }
        String type = fichier.getContentType();
        if (type == null || !type.startsWith("image/")) {
            throw new PhotoInvalideException("Le fichier envoyé n'est pas une image.");
        }
        try {
            byte[] contenu = fichier.getBytes();
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(contenu));
            if (image == null) {
                if (type.equals("image/jpeg") || type.equals("image/png") || type.equals("image/webp")) {
                    return new PhotoPreparee(contenu, type);
                }
                throw new PhotoInvalideException("Format d'image non pris en charge. Utilise une photo JPEG, PNG ou WebP.");
            }
            return new PhotoPreparee(redimensionner(image), "image/jpeg");
        } catch (IOException e) {
            throw new PhotoInvalideException("Impossible de lire la photo.");
        }
    }

    /**
     * Réduit une image pour que son plus grand côté fasse au plus {@link #TAILLE_MAX} pixels,
     * sur fond blanc (pour les PNG transparents), et l'encode en JPEG.
     *
     * @param source l'image d'origine
     * @return les octets du JPEG
     * @throws IOException si l'encodage échoue
     */
    private byte[] redimensionner(BufferedImage source) throws IOException {
        double echelle = Math.min(1.0, (double) TAILLE_MAX / Math.max(source.getWidth(), source.getHeight()));
        int largeur = (int) Math.round(source.getWidth() * echelle);
        int hauteur = (int) Math.round(source.getHeight() * echelle);
        BufferedImage cible = new BufferedImage(largeur, hauteur, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphique = cible.createGraphics();
        graphique.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphique.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        graphique.setColor(Color.WHITE);
        graphique.fillRect(0, 0, largeur, hauteur);
        graphique.drawImage(source, 0, 0, largeur, hauteur, null);
        graphique.dispose();
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        ImageIO.write(cible, "jpg", sortie);
        return sortie.toByteArray();
    }

    /**
     * Arrondit au dixième.
     *
     * @param valeur la valeur
     * @return la valeur arrondie
     */
    private double arrondir(double valeur) {
        return Math.round(valeur * 10) / 10.0;
    }

    /**
     * Photo prête à être analysée et enregistrée.
     *
     * @param contenu les octets de l'image
     * @param type    le type de l'image
     */
    private record PhotoPreparee(byte[] contenu, String type) {
    }
}
