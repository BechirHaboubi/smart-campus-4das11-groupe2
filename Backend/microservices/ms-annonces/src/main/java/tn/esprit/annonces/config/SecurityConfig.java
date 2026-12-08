package tn.esprit.annonces.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configuration de sécurité simplifiée pour le micro‑service ms‑annonces.
 *
 * - CSRF désactivé (API REST stateless).
 * - Tous les endpoints sous "/api/annonces/**" sont accessibles sans
 *   authentification (pour les tests). Vous pouvez restreindre cela
 *   en changeant {@code permitAll()} en une autorisation plus fine.
 * - Les autres requêtes restent protégées (ou libres selon votre besoin).
 * - HTTP Basic activé pour un accès rapide en local.
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // désactive la protection CSRF (inutile pour les API JSON)
            .csrf(csrf -> csrf.disable())
            // autorise les frames de même origine (nécessaire pour la console H2)
            .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
            // règle d'autorisation
            .authorizeHttpRequests(auth -> auth
                // autorise toutes les requêtes sans authentification
                .anyRequest().permitAll()
            )
            // active HTTP Basic (facultatif, utile pour tester via curl avec -u)
            .httpBasic(Customizer.withDefaults());
        return http.build();
    }
}
