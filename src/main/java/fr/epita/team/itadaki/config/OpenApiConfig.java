package fr.epita.team.itadaki.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration de la documentation de l'API (springdoc-openapi).
 * <p>
 * La documentation est visible dans Swagger UI sur {@code /swagger-ui.html}
 * et au format JSON sur {@code /v3/api-docs}.
 */
@Configuration
public class OpenApiConfig {

    /**
     * Décrit l'API : titre, version et description affichés en haut de Swagger UI.
     *
     * @return la description OpenAPI de l'application
     */
    @Bean
    public OpenAPI itadakiOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Itadaki API")
                .version("1.0")
                .description("Analyse nutritionnelle de plats à partir d'une photo, historique des repas et suivi de la consommation."));
    }
}
