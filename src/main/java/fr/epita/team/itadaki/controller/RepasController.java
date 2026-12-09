package fr.epita.team.itadaki.controller;

import fr.epita.team.itadaki.dto.CorrectionRequest;
import fr.epita.team.itadaki.dto.MomentRequest;
import fr.epita.team.itadaki.dto.ReanalyseRequest;
import fr.epita.team.itadaki.dto.RepasDto;
import fr.epita.team.itadaki.model.Moment;
import fr.epita.team.itadaki.model.Photo;
import fr.epita.team.itadaki.service.RepasService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.List;

/**
 * Contrôleur REST des repas, sous {@code /api/repas}.
 * <p>
 * Il reçoit les requêtes HTTP, valide les données envoyées et délègue tout le travail
 * à {@link RepasService}. Les erreurs sont transformées en réponses JSON par
 * {@link fr.epita.team.itadaki.exception.GestionnaireErreurs}.
 */
@RestController
@RequestMapping("/api/repas")
@RequiredArgsConstructor
@Tag(name = "Repas", description = "Analyse des photos de plats et historique des repas")
public class RepasController {

    /** Service qui contient la logique métier des repas. */
    private final RepasService repasService;

    /**
     * Analyse la photo d'un plat et enregistre le repas.
     * <p>
     * {@code POST /api/repas}, en multipart.
     *
     * @param photo  la photo du plat (JPEG, PNG ou WebP, 15 Mo au maximum)
     * @param moment le moment du repas ; s'il est absent, il est déduit de l'heure
     * @return le repas créé, avec son analyse
     * @throws fr.epita.team.itadaki.exception.PhotoInvalideException     si la photo est absente ou illisible (400)
     * @throws fr.epita.team.itadaki.exception.AnalyseImpossibleException si aucun plat n'est reconnu (422)
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Analyser la photo d'un plat",
            description = "Téléverse la photo d'une assiette. L'IA identifie le plat, ses aliments, ses macronutriments et ses calories.")
    @ApiResponse(responseCode = "201", description = "Repas analysé et enregistré")
    @ApiResponse(responseCode = "400", description = "Photo absente ou invalide")
    @ApiResponse(responseCode = "422", description = "Aucun plat détecté ou analyse impossible")
    public RepasDto analyser(
            @Parameter(description = "Photo du plat (JPEG, PNG ou WebP)") @RequestPart("photo") MultipartFile photo,
            @Parameter(description = "Moment du repas, déduit de l'heure s'il est absent") @RequestParam(required = false) Moment moment) {
        return repasService.analyserPhoto(photo, moment);
    }

    /**
     * Relance l'analyse de la photo quand l'utilisateur dit « Ce n'est pas ça ».
     * <p>
     * {@code POST /api/repas/{id}/reanalyse}
     *
     * @param id      l'identifiant du repas
     * @param demande les indications de l'utilisateur pour corriger l'IA
     * @return le repas mis à jour, avec la nouvelle analyse ajoutée à son historique
     * @throws fr.epita.team.itadaki.exception.RepasIntrouvableException si le repas n'existe pas (404)
     */
    @PostMapping("/{id}/reanalyse")
    @Operation(summary = "Relancer l'analyse avec des indications",
            description = "Quand l'IA s'est trompée, l'utilisateur explique son erreur et l'IA refait une analyse de la même photo.")
    @ApiResponse(responseCode = "200", description = "Nouvelle analyse effectuée")
    @ApiResponse(responseCode = "404", description = "Repas introuvable")
    public RepasDto reanalyser(@PathVariable Long id, @Valid @RequestBody ReanalyseRequest demande) {
        return repasService.reanalyser(id, demande.indications());
    }

    /**
     * Corrige un repas à la main (nom, moment, calories et macronutriments).
     * <p>
     * {@code PUT /api/repas/{id}}
     *
     * @param id         l'identifiant du repas
     * @param correction les nouvelles valeurs, validées par Bean Validation
     * @return le repas corrigé
     * @throws fr.epita.team.itadaki.exception.RepasIntrouvableException si le repas n'existe pas (404)
     */
    @PutMapping("/{id}")
    @Operation(summary = "Corriger manuellement un repas", description = "Remplace le nom, le moment, les calories et les macronutriments estimés.")
    @ApiResponse(responseCode = "200", description = "Repas corrigé")
    @ApiResponse(responseCode = "404", description = "Repas introuvable")
    public RepasDto corriger(@PathVariable Long id, @Valid @RequestBody CorrectionRequest correction) {
        return repasService.corriger(id, correction);
    }

    /**
     * Change le moment d'un repas (petit-déjeuner, déjeuner, collation ou dîner).
     * <p>
     * {@code PATCH /api/repas/{id}/moment}
     *
     * @param id      l'identifiant du repas
     * @param demande le nouveau moment
     * @return le repas modifié
     * @throws fr.epita.team.itadaki.exception.RepasIntrouvableException si le repas n'existe pas (404)
     */
    @PatchMapping("/{id}/moment")
    @Operation(summary = "Changer le moment d'un repas", description = "Classe le repas en petit-déjeuner, déjeuner, collation ou dîner.")
    @ApiResponse(responseCode = "200", description = "Moment modifié")
    @ApiResponse(responseCode = "404", description = "Repas introuvable")
    public RepasDto changerMoment(@PathVariable Long id, @Valid @RequestBody MomentRequest demande) {
        return repasService.changerMoment(id, demande.moment());
    }

    /**
     * Renvoie l'historique de tous les repas, du plus récent au plus ancien.
     * <p>
     * {@code GET /api/repas}
     *
     * @return la liste des repas avec leurs analyses
     */
    @GetMapping
    @Operation(summary = "Historique des repas", description = "Tous les repas, du plus récent au plus ancien, avec leurs analyses.")
    public List<RepasDto> historique() {
        return repasService.historique();
    }

    /**
     * Renvoie le détail d'un repas.
     * <p>
     * {@code GET /api/repas/{id}}
     *
     * @param id l'identifiant du repas
     * @return le repas, ses aliments et toutes ses analyses
     * @throws fr.epita.team.itadaki.exception.RepasIntrouvableException si le repas n'existe pas (404)
     */
    @GetMapping("/{id}")
    @Operation(summary = "Détail d'un repas")
    @ApiResponse(responseCode = "404", description = "Repas introuvable")
    public RepasDto trouver(@PathVariable Long id) {
        return repasService.trouver(id);
    }

    /**
     * Renvoie la photo d'un repas, avec son type d'image et un cache de 30 jours.
     * <p>
     * {@code GET /api/repas/{id}/photo}
     *
     * @param id l'identifiant du repas
     * @return les octets de l'image
     * @throws fr.epita.team.itadaki.exception.RepasIntrouvableException si le repas n'existe pas (404)
     */
    @GetMapping("/{id}/photo")
    @Operation(summary = "Photo d'un repas")
    @ApiResponse(responseCode = "404", description = "Repas introuvable")
    public ResponseEntity<byte[]> photo(@PathVariable Long id) {
        Photo photo = repasService.photo(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.getType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)))
                .body(photo.getContenu());
    }

    /**
     * Supprime un repas, avec sa photo et ses analyses.
     * <p>
     * {@code DELETE /api/repas/{id}}, répond 204 sans contenu.
     *
     * @param id l'identifiant du repas
     * @throws fr.epita.team.itadaki.exception.RepasIntrouvableException si le repas n'existe pas (404)
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un repas")
    @ApiResponse(responseCode = "404", description = "Repas introuvable")
    public void supprimer(@PathVariable Long id) {
        repasService.supprimer(id);
    }
}
