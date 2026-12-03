package tn.fst.achat.operateur.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI operateurOpenApi() {
        return new OpenAPI()
                .info(new Info().title("Operateur Service API").version("1.0")
                        .description("Operators and the invoices assigned to them"))
                .servers(List.of(
                        new Server().url("/api").description("Through the API Gateway"),
                        new Server().url("/").description("Direct call to this instance")));
    }
}
