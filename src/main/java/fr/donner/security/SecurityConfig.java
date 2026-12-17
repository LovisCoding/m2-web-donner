package fr.donner.security;

import fr.donner.repo.PersonRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/", "/annonces", "/annonces/", "/annonces/{id:[0-9]+}",
                                "/annonces/{id:[0-9]+}/", "/api/annonces", "/api/annonces/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/personnes").permitAll()
                        .requestMatchers("/login", "/inscription", "/inscription/", "/error", "/style.css",
                                "/h2-console/**").permitAll()
                        .anyRequest().authenticated())
                .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/annonces").permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/annonces"))
                .httpBasic(basic -> {})
                // API clients and JSON requests get a 401 instead of a redirect to the login page
                .exceptionHandling(e -> e.defaultAuthenticationEntryPointFor(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                        new OrRequestMatcher(new AntPathRequestMatcher("/api/**"), SecurityConfig::wantsJson)))
                .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**", "/h2-console/**"))
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()));
        return http.build();
    }

    private static boolean wantsJson(HttpServletRequest request) {
        String accept = request.getHeader(HttpHeaders.ACCEPT);
        return accept != null && accept.contains("json") && !accept.contains("text/html");
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(PersonRepository people) {
        return email -> people.findByEmailIgnoreCase(email)
                .filter(p -> p.getPasswordHash() != null)
                .map(p -> User.withUsername(p.getEmail()).password(p.getPasswordHash()).roles(p.getRole()).build())
                .orElseThrow(() -> new UsernameNotFoundException(email));
    }
}
