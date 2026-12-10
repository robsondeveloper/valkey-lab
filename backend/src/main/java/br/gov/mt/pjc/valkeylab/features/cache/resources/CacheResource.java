package br.gov.mt.pjc.valkeylab.features.cache.resources;

import br.gov.mt.pjc.valkeylab.features.cache.dtos.CidadeDto;
import br.gov.mt.pjc.valkeylab.features.cache.dtos.ClimaResultadoDto;
import br.gov.mt.pjc.valkeylab.features.cache.dtos.EntradaCacheDto;
import br.gov.mt.pjc.valkeylab.features.cache.services.CacheService;
import br.gov.mt.pjc.valkeylab.shared.dtos.RemocaoDto;
import br.gov.mt.pjc.valkeylab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.List;

@Path("/cache")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Cache", description = "Strings + TTL: padrão cache-aside em frente a uma API lenta")
public class CacheResource {

    @Inject
    CacheService service;

    @GET
    @Path("/cidades")
    @Operation(summary = "Listar cidades disponíveis")
    public List<CidadeDto> listarCidades() {
        return service.listarCidades();
    }

    @GET
    @Path("/clima/{cidadeId}")
    @Operation(summary = "Buscar clima (cache-aside: GET → fonte lenta → SET EX)")
    public ResultadoDto<ClimaResultadoDto> buscarClima(
            @Parameter(description = "Identificador da cidade", example = "cuiaba") @PathParam("cidadeId") String cidadeId,
            @Parameter(description = "Tempo de vida do cache em segundos", example = "30")
            @QueryParam("ttl") @DefaultValue("30")
            @Min(value = 5, message = "O TTL mínimo é 5 segundos")
            @Max(value = 300, message = "O TTL máximo é 300 segundos") long ttl) {
        return service.buscarClima(cidadeId, ttl);
    }

    @GET
    @Path("/clima")
    @Operation(summary = "Listar entradas em cache com o TTL restante")
    public ResultadoDto<List<EntradaCacheDto>> listarEntradas() {
        return service.listarEntradas();
    }

    @DELETE
    @Path("/clima/{cidadeId}")
    @Operation(summary = "Invalidar o cache de uma cidade (DEL)")
    public ResultadoDto<RemocaoDto> invalidar(
            @Parameter(description = "Identificador da cidade", example = "cuiaba") @PathParam("cidadeId") String cidadeId) {
        return service.invalidar(cidadeId);
    }
}
