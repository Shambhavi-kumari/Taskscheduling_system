package com.promanage.config;

import com.promanage.service.ProManageUserDetailsService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

/**
 * SecurityConfig
 *
 * Configures Spring Security with:
 *  - Session-based authentication (not JWT, since it's a simple web app)
 *  - Custom login/logout at /auth/*
 *  - BCrypt password hashing
 *
 * Role Rules:
 *  - ADMIN  → full access (GET + POST + DELETE on /api/*)
 *  - VIEWER → read-only (GET only on /api/*)
 *  - Anyone → can access /login.html, /auth/login, /auth/register
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final ProManageUserDetailsService userDetailsService;

    public SecurityConfig(ProManageUserDetailsService userDetailsService) {
        this.userDetailsService = userDetailsService;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return new ProviderManager(provider);
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // Disable CSRF for API calls from JS (SPA pattern)
            .csrf(csrf -> csrf
                .ignoringRequestMatchers("/auth/**", "/api/**")
            )

            .authorizeHttpRequests(auth -> auth
                // Public: login page, register endpoint, static assets
                .requestMatchers("/login.html", "/auth/login", "/auth/register", "/auth/logout").permitAll()

                // ADMIN only: create/delete projects, generate/save schedule
                .requestMatchers(HttpMethod.POST,   "/api/projects").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/projects/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST,   "/api/schedule/**").hasRole("ADMIN")

                // Both roles: read projects, alerts, schedule (GET)
                .requestMatchers(HttpMethod.GET, "/api/**").hasAnyRole("ADMIN","VIEWER")

                // The main app HTML requires login
                .requestMatchers("/index.html", "/").authenticated()

                // Everything else (CSS, fonts, JS loaded by pages): authenticated
                .anyRequest().authenticated()
            )

            // When an unauthenticated request hits the API → return 401 (not redirect)
            .exceptionHandling(ex -> ex
                .defaultAuthenticationEntryPointFor(
                    new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                    request -> request.getRequestURI().startsWith("/api/")
                )
                // For page requests, redirect to login page
                .authenticationEntryPoint((request, response, authException) -> {
                    String uri = request.getRequestURI();
                    if (uri.startsWith("/api/")) {
                        response.sendError(HttpStatus.UNAUTHORIZED.value(), "Unauthorized");
                    } else {
                        response.sendRedirect("/login.html");
                    }
                })
            )

            // Use session-based authentication (default Spring Security)
            .sessionManagement(session -> session
                .maximumSessions(5)
            );

        return http.build();
    }
}
