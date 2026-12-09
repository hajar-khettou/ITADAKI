package fr.epita.team.itadaki;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Point d'entrée de l'application Itadaki.
 * <p>
 * Itadaki est un POC d'application de nutrition : l'utilisateur envoie la photo de son assiette,
 * une IA multimodale reconnaît le plat et ses aliments, puis le serveur calcule les calories
 * et les macronutriments. Les repas sont enregistrés dans une base H2 et consultables
 * dans un journal, un historique et des statistiques.
 */
@SpringBootApplication
public class ItadakiApplication {

    /**
     * Démarre l'application Spring Boot (serveur web sur le port 8080).
     *
     * @param args les arguments de la ligne de commande, transmis à Spring
     */
    public static void main(String[] args) {
        SpringApplication.run(ItadakiApplication.class, args);
    }
}
