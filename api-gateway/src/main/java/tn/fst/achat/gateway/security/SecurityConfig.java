package tn.fst.achat.gateway.security;

import java.util.List;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.userdetails.MapReactiveUserDetailsService;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.authentication.HttpStatusServerEntryPoint;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;

/**
 * Security at the single entry point of the system.
 * <ul>
 *   <li>Reads (GET / HEAD) are public: lists, Swagger, Test Lab page, frontend.</li>
 *   <li>Writes (POST / PUT / PATCH / DELETE) on {@code /api/**} and the Test Lab actions
 *       ({@code /lab-api/**}: container control, circuit breaker reset) require an ADMIN login
 *       (HTTP Basic). Failure injection ({@code /api/chaos/**}) is therefore protected too.</li>
 *   <li>Stateless: credentials are checked on every request, no session.</li>
 * </ul>
 * Calls between microservices (OpenFeign) do not go through the gateway and are not affected.
 */
@Configuration
@EnableWebFluxSecurity
@EnableConfigurationProperties(GatewayUsersProperties.class)
public class SecurityConfig {

    @Bean
    SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        // 401 without "WWW-Authenticate: Basic", so browsers do not show their own login popup:
        // the frontend and the Test Lab display their own login form instead.
        HttpStatusServerEntryPoint unauthorized = new HttpStatusServerEntryPoint(HttpStatus.UNAUTHORIZED);
        return http
                // Stateless REST API authenticated with a header (no cookie): CSRF does not apply.
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .logout(ServerHttpSecurity.LogoutSpec::disable)
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .httpBasic(basic -> basic.authenticationEntryPoint(unauthorized))
                .exceptionHandling(e -> e.authenticationEntryPoint(unauthorized))
                .authorizeExchange(auth -> auth
                        .pathMatchers(HttpMethod.OPTIONS).permitAll()
                        .pathMatchers(HttpMethod.GET).permitAll()
                        .pathMatchers(HttpMethod.HEAD).permitAll()
                        .pathMatchers("/api/**", "/lab-api/**").hasRole("ADMIN")
                        .anyExchange().permitAll())
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    MapReactiveUserDetailsService userDetailsService(GatewayUsersProperties properties) {
        List<UserDetails> users = properties.users().stream()
                .map(u -> User.withUsername(u.username())
                        .password(u.password())
                        .roles(u.roles().toArray(String[]::new))
                        .build())
                .toList();
        return new MapReactiveUserDetailsService(users);
    }
}
