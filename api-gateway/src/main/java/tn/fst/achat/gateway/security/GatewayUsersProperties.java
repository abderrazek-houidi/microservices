package tn.fst.achat.gateway.security;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Users allowed to send write requests through the gateway (config-repo/api-gateway.yml).
 * Passwords are stored encoded, e.g. {@code {bcrypt}$2a$10$...}.
 */
@ConfigurationProperties(prefix = "gateway.security")
public record GatewayUsersProperties(List<User> users) {

    public record User(String username, String password, List<String> roles) {
    }
}
