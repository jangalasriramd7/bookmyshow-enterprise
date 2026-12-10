package com.bms.inventory;

import java.util.*;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfiguration {
    @org.springframework.beans.factory.annotation.Value("${CORS_ALLOWED_ORIGINS:http://localhost:4200}")
    private String allowedOrigins;
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/health", "/actuator/info", "/api/v1/internal/**").permitAll()



                .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/v1/inventory/**").permitAll()
                 .requestMatchers(org.springframework.http.HttpMethod.POST, "/api/v1/inventory/**").hasRole("ADMIN")
                .requestMatchers(org.springframework.http.HttpMethod.POST, "/api/v1/seat-holds/*/confirm").hasRole("ADMIN")

                .anyRequest().hasAnyRole("CUSTOMER", "ADMIN"))
            .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));
        return http.build();
    }


    @Bean
    org.springframework.web.cors.CorsConfigurationSource corsConfigurationSource() {
        var cors = new org.springframework.web.cors.CorsConfiguration();
        cors.setAllowedOrigins(java.util.Arrays.stream(allowedOrigins.split(","))
            .map(String::trim).filter(value -> !value.isBlank()).toList());
        cors.setAllowedMethods(java.util.List.of("GET", "POST", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(java.util.List.of("Authorization", "Content-Type", "Idempotency-Key", "X-Provider-Signature"));
        cors.setAllowCredentials(true);
        var source = new org.springframework.web.cors.UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
    }

    @Bean
    Converter<Jwt, ? extends AbstractAuthenticationToken> jwtAuthenticationConverter() {
        return jwt -> {
            Map<String, Object> realm = jwt.getClaim("realm_access");
            Collection<String> roles = realm != null && realm.get("roles") instanceof Collection<?>
                ? ((Collection<?>) realm.get("roles")).stream().map(Object::toString).toList()
                : List.of();
            var authorities = roles.stream().map(r -> new SimpleGrantedAuthority("ROLE_" + r.toUpperCase(Locale.ROOT)))
                .collect(Collectors.toCollection(ArrayList::new));
            Collection<String> scopes = Arrays.asList(jwt.getClaimAsString("scope") == null ? "" :
                jwt.getClaimAsString("scope").split(" "));
            scopes.stream().filter(s -> !s.isBlank()).map(s -> new SimpleGrantedAuthority("SCOPE_" + s))
                .forEach(authorities::add);
            return new JwtAuthenticationToken(jwt, authorities, jwt.getSubject());
        };
    }
}
