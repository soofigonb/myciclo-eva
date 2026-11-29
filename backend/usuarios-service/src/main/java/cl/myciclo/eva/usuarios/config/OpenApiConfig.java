package cl.myciclo.eva.usuarios.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI usuariosOpenAPI() {
        String esquemaBearer = "bearerAuth";
        return new OpenAPI()
                .addServersItem(new Server().url("/"))
                .info(new Info()
                        .title("MyCiclo EVA - Usuarios Service")
                        .version("v1")
                        .description("Registro, inicio de sesión y gestión de perfil de usuario"))
                .components(new Components()
                        .addSecuritySchemes(esquemaBearer, new SecurityScheme()
                                .name(esquemaBearer)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
