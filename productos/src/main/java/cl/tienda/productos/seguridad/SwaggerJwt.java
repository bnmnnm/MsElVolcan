package cl.tienda.productos.seguridad;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Agrega el botón "Authorize" (candado) a Swagger: pega ahí el token que devuelve POST /api/usuarios/login.
@Configuration
public class SwaggerJwt {

    @Bean
    OpenApiCustomizer jwtEnSwagger() {
        return openApi -> {
            openApi.addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
            Components componentes = openApi.getComponents() == null ? new Components() : openApi.getComponents();
            componentes.addSecuritySchemes("bearerAuth", new SecurityScheme()
                    .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")
                    .description("Token JWT que entrega POST /api/usuarios/login"));
            openApi.setComponents(componentes);
        };
    }
}
