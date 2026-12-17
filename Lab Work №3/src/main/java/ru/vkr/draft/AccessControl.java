package ru.vkr.draft;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.security.config.Customizer.withDefaults;

@Configuration
public class AccessControl {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain api(HttpSecurity http) throws Exception {
        return http
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .csrf(csrf -> csrf.ignoringRequestMatchers(request ->
                "1".equals(request.getHeader("X-Draft-Request"))
                    && request.getServletPath().startsWith("/api/specialists/")))
            .authorizeHttpRequests(auth -> auth
                .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
                .requestMatchers("/api/**").hasRole("SPECIALIST")
                .anyRequest().denyAll())
            .httpBasic(withDefaults())
            .build();
    }

    public void checkOwner(AccountPrincipal user, long specialistId) {
        if (user == null || !Long.valueOf(specialistId).equals(user.specialistId())) {
            throw new ResponseStatusException(FORBIDDEN);
        }
    }
}
