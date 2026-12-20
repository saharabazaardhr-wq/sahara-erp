package in.saharabazaar.erp.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** OpenAPI/Swagger metadata for the ERP API (Blueprint §9, Appendix A). */
@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI saharaErpOpenApi() {
        return new OpenAPI().info(new Info()
            .title("Sahara Bazaar ERP API")
            .version("v1")
            .description("Enterprise Retail Management System — REST API (/api/v1)")
            .license(new License().name("Proprietary — Sahara Bazaar India Pvt Ltd")));
    }
}
