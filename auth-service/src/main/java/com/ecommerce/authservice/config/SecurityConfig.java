package com.ecommerce.authservice.config;// SecurityConfig.java
import com.ecommerce.authservice.config.KeycloakRoleConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity; // Spring Security 6
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableMethodSecurity() // enable @PreAuthorize
public class SecurityConfig {

    private static final String CLIENT_ID = "product-client";

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        JwtAuthenticationConverter jwtAuthenticationConverter = new JwtAuthenticationConverter();
        // set our converter which extracts roles from resource_access and realm_access
        jwtAuthenticationConverter.setJwtGrantedAuthoritiesConverter(new KeycloakRoleConverter(CLIENT_ID));

        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource())) // enable CORS with custom config
                .csrf(AbstractHttpConfigurer::disable) // disable CSRF for stateless REST APIs
                .authorizeHttpRequests(auth -> auth
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
                );

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        // ✅ Allow specific origins
        configuration.setAllowedOrigins(List.of(
                "*"
        ));

        // ✅ Allow specific HTTP methods
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE"));

        // ✅ Allow specific headers (important for JWT tokens!)
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));

        // ✅ Allow sending cookies/auth headers
        configuration.setAllowCredentials(true);

        // Apply this config to all paths
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);

        return source;
    }

}
