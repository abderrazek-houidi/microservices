package tn.fst.achat.fournisseur.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI fournisseurOpenApi() {
        return new OpenAPI()
                .info(new Info().title("Fournisseur Service API").version("1.0")
                        .description("Suppliers, supplier details and business sectors"))
                .servers(List.of(
                        new Server().url("/api").description("Through the API Gateway"),
                        new Server().url("/").description("Direct call to this instance")));
    }
}
