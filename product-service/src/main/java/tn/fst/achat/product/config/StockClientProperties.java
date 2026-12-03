package tn.fst.achat.product.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Getter;
import lombok.Setter;

/**
 * Where product-service sends its calls to stock-service.
 * <p>Empty {@code url-override} (default): the Eureka name {@code stock-service} is used,
 * load balanced between instances. Setting it (in config-repo/product-service.yml then
 * POST /actuator/refresh) simulates a misconfigured URL between microservices.
 * The bean is rebound automatically on refresh, no restart needed.
 */
@ConfigurationProperties(prefix = "clients.stock-service")
@Getter
@Setter
public class StockClientProperties {

    private String urlOverride;
}
