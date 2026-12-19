package com.job.jobsearch.auth.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationManagers;
import org.springframework.security.authorization.AuthorityAuthorizationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

@Configuration
@EnableMethodSecurity   // turns on @PreAuthorize("hasRole('EMPLOYER')") on controller/service methods
public class SecurityConfig {

    // demo mode (like drive / ecommerce): the demo accounts' passwords are public, so they only READ
    private final boolean demoReadOnly;

    public SecurityConfig(@Value("${app.demo.read-only:true}") boolean demoReadOnly) {
        this.demoReadOnly = demoReadOnly;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/api/auth/**").permitAll()
                        // public: job search, job detail, company pages, categories
                        .requestMatchers(HttpMethod.GET, "/api/jobs/**", "/api/companies/**", "/api/categories").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/admin/**").access(AuthorizationManagers.allOf(
                                AuthorityAuthorizationManager.hasRole("ADMIN"), loggedInButNotDemo()))
                        // reading: any logged-in user; the CANDIDATE / EMPLOYER checks are @PreAuthorize on the methods
                        .requestMatchers(HttpMethod.GET).authenticated()
                        // writing: logged in, and not a read-only demo account
                        .anyRequest().access(loggedInButNotDemo()))
                // a refused demo write gets a readable message, not an empty 403
                .exceptionHandling(e -> e.accessDeniedHandler((request, response, ex) -> {
                    response.setStatus(403);
                    response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
                    String detail = isDemo(SecurityContextHolder.getContext().getAuthentication())
                            ? "This is a read-only demo account: browse freely, changes are turned off"
                            : "You are not allowed to do this";
                    response.getWriter().write("{\"status\":403,\"title\":\"Forbidden\",\"detail\":\"" + detail + "\"}");
                }))
                // the filter that reads "Authorization: Bearer <token>" and checks it with the JwtDecoder bean (JwtConfig)
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()));
        return http.build();
    }

    private AuthorizationManager<RequestAuthorizationContext> loggedInButNotDemo() {
        return (authentication, context) -> {
            Authentication auth = authentication.get();
            boolean loggedIn = auth instanceof JwtAuthenticationToken && auth.isAuthenticated();
            return new AuthorizationDecision(loggedIn && !(demoReadOnly && isDemo(auth)));
        };
    }

    // the "demo" claim is set by JwtService from users.demo
    private static boolean isDemo(Authentication auth) {
        return auth instanceof JwtAuthenticationToken jwt
                && Boolean.TRUE.equals(jwt.getToken().getClaimAsBoolean("demo"));
    }

    // "role": "EMPLOYER" in the token becomes ROLE_EMPLOYER, the name that hasRole("EMPLOYER") looks for
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("role");
        roles.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);
        return converter;
    }
}
