package fr.epita.team.itadaki.service;

import fr.epita.team.itadaki.dto.AnalyseIa;
import fr.epita.team.itadaki.model.Repas;

/**
 * Service qui envoie la photo d'un plat au modèle d'IA et récupère son analyse.
 * <p>
 * Le reste de l'application ne dépend que de cette interface : pour changer de fournisseur
 * (Groq aujourd'hui, Ollama en local demain), seule l'implémentation change.
 */
public interface AnalyseIaService {

    /**
     * Première analyse d'une photo.
     *
     * @param photo    les octets de l'image
     * @param typeMime le type de l'image, par exemple "image/jpeg"
     * @return le plat reconnu, ses aliments avec leurs valeurs pour 100 g, l'appréciation et un conseil
     */
    AnalyseIa analyser(byte[] photo, String typeMime);

    /**
     * Nouvelle analyse de la même photo, quand l'utilisateur dit « Ce n'est pas ça ».
     *
     * @param photo       les octets de l'image
     * @param typeMime    le type de l'image
     * @param repas       le repas, dont on rappelle les analyses précédentes au modèle
     * @param indications ce que l'utilisateur a écrit pour corriger l'IA
     * @return la nouvelle analyse
     */
    AnalyseIa reanalyser(byte[] photo, String typeMime, Repas repas, String indications);
}
