package com.enterprise.api.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

/**
 * Spring Security configuration.
 *
 * Security controls implemented:
 * - Stateless session (JWT-ready, no server-side session)
 * - CSRF disabled for stateless REST API
 * - Security response headers (HSTS, X-Frame-Options, CSP, etc.)
 * - Actuator health endpoint public (needed for K8s probes)
 * - All other endpoints require authentication
 *
 * In production: replace permitAll() on /api/** with JWT validation.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // Stateless — no HTTP session, each request must be authenticated
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

            // CSRF not needed for stateless REST APIs
            .csrf(csrf -> csrf.disable())

            // Authorization rules
            .authorizeHttpRequests(auth -> auth
                // K8s probes need unauthenticated access to health endpoints
                .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                // Prometheus scraping — restrict to internal network in production
                .requestMatchers("/actuator/prometheus").permitAll()
                // API info endpoints
                .requestMatchers("/actuator/info").permitAll()
                // Demo mode: API open — replace with .authenticated() + JWT in production
                .requestMatchers("/api/**").permitAll()
                // Everything else requires authentication
                .anyRequest().authenticated()
            )

            // Security response headers
            .headers(headers -> headers
                // HSTS — force HTTPS for 1 year
                .httpStrictTransportSecurity(hsts -> hsts
                    .includeSubDomains(true)
                    .maxAgeInSeconds(31536000))
                // Prevent clickjacking
                .frameOptions(frame -> frame.deny())
                // Prevent MIME sniffing
                .contentTypeOptions(ct -> {})
                // Referrer policy
                .referrerPolicy(referrer ->
                    referrer.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                // Content Security Policy
                .contentSecurityPolicy(csp ->
                    csp.policyDirectives("default-src 'self'; frame-ancestors 'none'"))
            );

        return http.build();
    }
}
