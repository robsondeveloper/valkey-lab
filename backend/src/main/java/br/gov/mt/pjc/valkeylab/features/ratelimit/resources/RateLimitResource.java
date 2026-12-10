package br.gov.mt.pjc.valkeylab.features.ratelimit.resources;

import br.gov.mt.pjc.valkeylab.features.ratelimit.dtos.RateLimitDto;
import br.gov.mt.pjc.valkeylab.features.ratelimit.dtos.RateLimitRequestDto;
import br.gov.mt.pjc.valkeylab.features.ratelimit.dtos.ResultadoRateLimitDto;
import br.gov.mt.pjc.valkeylab.features.ratelimit.services.RateLimitService;
import br.gov.mt.pjc.valkeylab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/rate-limit")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Rate limit", description = "Limite de requisições por janela fixa com INCR + EXPIRE NX")
public class RateLimitResource {

    private static final int STATUS_MUITAS_REQUISICOES = 429;

    @Inject
    RateLimitService service;

    @POST
    @Path("/requisicoes")
    @Operation(summary = "Simular uma requisição sujeita a rate limit")
    @APIResponse(responseCode = "200", description = "Requisição permitida",
            content = @Content(schema = @Schema(implementation = ResultadoRateLimitDto.class)))
    @APIResponse(responseCode = "429", description = "Limite excedido na janela atual",
            content = @Content(schema = @Schema(implementation = ResultadoRateLimitDto.class)))
    public Response registrarRequisicao(@RequestBody @Valid RateLimitRequestDto request) {
        ResultadoDto<RateLimitDto> resultado = service.registrarRequisicao(request);
        int status = resultado.getDados().isPermitido() ? 200 : STATUS_MUITAS_REQUISICOES;
        return Response.status(status).entity(resultado).build();
    }
}
