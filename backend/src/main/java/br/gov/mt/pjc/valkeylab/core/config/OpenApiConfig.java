package br.gov.mt.pjc.valkeylab.core.config;

import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;
import org.eclipse.microprofile.openapi.annotations.OpenAPIDefinition;
import org.eclipse.microprofile.openapi.annotations.info.Info;

/**
 * Define o prefixo {@code /api} para todos os recursos REST e os metadados do Swagger.
 */
@ApplicationPath("/api")
@OpenAPIDefinition(info = @Info(
        title = "Valkey Lab API",
        version = "1.0",
        description = "API didática para aprender Valkey: cada resposta mostra os comandos enviados ao servidor."))
public class OpenApiConfig extends Application {
}
