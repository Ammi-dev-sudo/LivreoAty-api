package com.example.tpe.livraison.security;

import com.example.tpe.livraison.repository.UserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.Customizer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, UserRepository userRepository) throws Exception {
        return http.cors(Customizer.withDefaults())
                .csrf(c -> c.ignoringRequestMatchers("/api/**"))
                .authorizeHttpRequests(a -> a.requestMatchers("/", "/login", "/inscription", "/inscription/**",
                        "/livraison.css", "/css/**", "/js/**", "/images/**", "/favicon.ico",
                        "/error", "/error/**")
                    .permitAll()
                        // Identification du client Angular (Basic Auth)
                        .requestMatchers("/api/auth/**").authenticated()
                        // --- Interface web ---
                        .requestMatchers("/app/livreur/**").hasRole("LIVREUR")
                        .requestMatchers("/app/entreprise/**").hasAnyRole("ENTREPRISE", "ADMIN", "MANAGER")
                        .requestMatchers("/app/client/**").hasAnyRole("CLIENT", "USER", "ADMIN", "MANAGER")
                        .requestMatchers("/livraison/utilisateurs", "/livraison/utilisateurs/**").hasRole("ADMIN")
                        .requestMatchers("/livraison/escalades", "/livraison/escalades/**")
                            .hasAnyRole("ADMIN", "MANAGER", "OPERATOR")
                        .requestMatchers("/livraison/tarifs").hasAnyRole("ADMIN", "MANAGER")
                        .requestMatchers("/livraison/**").hasAnyRole("ADMIN", "MANAGER", "OPERATOR", "USER")
                        // --- API - tarification ---
                        .requestMatchers("/api/tariffs/**").hasAnyRole("ADMIN", "MANAGER")
                        // La grille tarifaire est consultable par les entreprises et clients (estimation)
                        .requestMatchers(HttpMethod.GET, "/api/tariffs")
                            .hasAnyRole("ADMIN", "MANAGER", "ENTREPRISE", "CLIENT")
                        // --- API - statistiques ---
                        .requestMatchers("/api/statistics/**").hasAnyRole("ADMIN", "MANAGER")
                        // --- API - gestion des livreurs (ressources) ---
                        .requestMatchers(HttpMethod.POST, "/api/deliverers/**").hasAnyRole("ADMIN", "MANAGER")
                        .requestMatchers(HttpMethod.PUT, "/api/deliverers/**").hasAnyRole("ADMIN", "MANAGER")
                        .requestMatchers(HttpMethod.PATCH, "/api/deliverers/**").hasAnyRole("ADMIN", "MANAGER")
                        .requestMatchers(HttpMethod.DELETE, "/api/deliverers/**").hasAnyRole("ADMIN", "MANAGER")
                        .requestMatchers(HttpMethod.GET, "/api/deliverers/**")
                            .hasAnyRole("ADMIN", "MANAGER", "OPERATOR", "LIVREUR", "ENTREPRISE")
                        // --- API - incidents ---
                        .requestMatchers(HttpMethod.POST, "/api/orders/*/incidents")
                            .hasAnyRole("ADMIN", "MANAGER", "OPERATOR", "LIVREUR")
                        .requestMatchers(HttpMethod.POST, "/api/incidents/*/resolve").hasAnyRole("ADMIN", "MANAGER")
                        .requestMatchers(HttpMethod.GET, "/api/incidents/**", "/api/incidents")
                            .hasAnyRole("ADMIN", "MANAGER", "OPERATOR")
                        // --- API - suivi GPS : seul le livreur transmet sa position ---
                        .requestMatchers(HttpMethod.POST, "/api/tracking/*/departed", "/api/tracking/*/arrived",
                                "/api/tracking/*/position").hasRole("LIVREUR")
                        // --- API - commandes : actions sensibles restreintes ---
                        .requestMatchers(HttpMethod.POST, "/api/orders/*/assign")
                            .hasAnyRole("ADMIN", "MANAGER", "OPERATOR")
                        .requestMatchers(HttpMethod.POST, "/api/orders/*/cancel")
                            .hasAnyRole("ADMIN", "MANAGER", "OPERATOR", "CLIENT", "ENTREPRISE")
                        .requestMatchers(HttpMethod.POST, "/api/orders/*/*")
                            .hasAnyRole("ADMIN", "MANAGER", "OPERATOR", "LIVREUR")
                        // Les commandes sont reservees aux clients, entreprises, livreurs et personnel
                        .requestMatchers("/api/orders/**")
                            .hasAnyRole("ADMIN", "MANAGER", "OPERATOR", "LIVREUR", "CLIENT", "ENTREPRISE")
                        .requestMatchers("/api/**")
                            .hasAnyRole("ADMIN", "MANAGER", "OPERATOR", "LIVREUR", "CLIENT", "ENTREPRISE", "USER")
                        .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults())
                .exceptionHandling(handling -> handling
                        .defaultAuthenticationEntryPointFor(
                                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                                request -> request.getRequestURI().startsWith("/api/")))
                .formLogin(form -> form.loginPage("/login")
                    .successHandler(new RoleAwareAuthenticationSuccessHandler(userRepository))
                    .failureUrl("/login?error=true").permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/login?logout=true").permitAll()).build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
