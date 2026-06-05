package tn.esprit.espritconnect.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration Swagger UI / OpenAPI 3.
 *
 * Déclare deux headers de dev (X-Dev-Role et X-Dev-User-Id) comme schémas de sécurité
 * pour que le bouton "Authorize" de Swagger UI permette de simuler un utilisateur connecté
 * sans passer par le JWT du Membre 1.
 *
 * Ces headers sont consommés par DevAuthFilter (activable via app.dev-auth-bypass=true).
 */
@Configuration
public class OpenApiConfig {

    private static final String DEV_ROLE = "X-Dev-Role";
    private static final String DEV_USER = "X-Dev-User-Id";

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("Esprit Connect — Module 4 : Emploi & Opportunités")
                .version("0.1.0")
                .description("API REST du module 4 (Membre 4). Cliquer sur 'Authorize' pour " +
                             "renseigner le rôle et l'id utilisateur simulés (ADMIN, RECRUITER, ALUMNI, STUDENT)."))
            .components(new Components()
                .addSecuritySchemes(DEV_ROLE, new SecurityScheme()
                    .type(SecurityScheme.Type.APIKEY)
                    .in(SecurityScheme.In.HEADER)
                    .name(DEV_ROLE)
                    .description("Rôle simulé : ADMIN | RECRUITER | ALUMNI | STUDENT"))
                .addSecuritySchemes(DEV_USER, new SecurityScheme()
                    .type(SecurityScheme.Type.APIKEY)
                    .in(SecurityScheme.In.HEADER)
                    .name(DEV_USER)
                    .description("ID utilisateur simulé (mettre 1 pour les tests)")))
            .addSecurityItem(new SecurityRequirement()
                .addList(DEV_ROLE)
                .addList(DEV_USER));
    }
}
