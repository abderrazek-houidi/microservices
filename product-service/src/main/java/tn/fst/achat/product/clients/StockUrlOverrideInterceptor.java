package tn.fst.achat.product.clients;

import org.springframework.stereotype.Component;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import lombok.extern.slf4j.Slf4j;
import tn.fst.achat.product.config.StockClientProperties;

/** Sends stock-service calls to the configured URL when an override is set. */
@Component
@Slf4j
public class StockUrlOverrideInterceptor implements RequestInterceptor {

    private final StockClientProperties properties;

    public StockUrlOverrideInterceptor(StockClientProperties properties) {
        this.properties = properties;
    }

    @Override
    public void apply(RequestTemplate template) {
        String override = properties.getUrlOverride();
        if (override != null && !override.isBlank()
                && "stock-service".equals(template.feignTarget().name())) {
            log.warn("Calling stock-service through the configured URL {}", override);
            template.target(override);
        }
    }
}
