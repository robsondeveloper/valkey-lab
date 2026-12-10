package br.gov.mt.pjc.valkeylab.features.contadores.resources;

import br.gov.mt.pjc.valkeylab.features.contadores.dtos.ContadorDto;
import br.gov.mt.pjc.valkeylab.features.contadores.services.ContadorService;
import br.gov.mt.pjc.valkeylab.shared.constants.Padroes;
import br.gov.mt.pjc.valkeylab.shared.dtos.RemocaoDto;
import br.gov.mt.pjc.valkeylab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.List;

@Path("/contadores")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Contadores", description = "Contadores atômicos com INCR, INCRBY, DECR e DECRBY")
public class ContadorResource {

    @Inject
    ContadorService service;

    @GET
    @Operation(summary = "Listar contadores (SCAN + MGET)")
    public ResultadoDto<List<ContadorDto>> listar() {
        return service.listar();
    }

    @POST
    @Path("/{nome}/incrementar")
    @Operation(summary = "Incrementar contador (INCR / INCRBY)")
    public ResultadoDto<ContadorDto> incrementar(
            @Parameter(description = "Nome do contador", example = "visitas")
            @PathParam("nome") @Pattern(regexp = Padroes.IDENTIFICADOR, message = Padroes.MENSAGEM_IDENTIFICADOR) String nome,
            @Parameter(description = "Quanto somar", example = "1")
            @QueryParam("passo") @DefaultValue("1")
            @Min(value = 1, message = "O passo mínimo é 1")
            @Max(value = 1000, message = "O passo máximo é 1000") long passo) {
        return service.incrementar(nome, passo);
    }

    @POST
    @Path("/{nome}/decrementar")
    @Operation(summary = "Decrementar contador (DECR / DECRBY)")
    public ResultadoDto<ContadorDto> decrementar(
            @Parameter(description = "Nome do contador", example = "visitas")
            @PathParam("nome") @Pattern(regexp = Padroes.IDENTIFICADOR, message = Padroes.MENSAGEM_IDENTIFICADOR) String nome,
            @Parameter(description = "Quanto subtrair", example = "1")
            @QueryParam("passo") @DefaultValue("1")
            @Min(value = 1, message = "O passo mínimo é 1")
            @Max(value = 1000, message = "O passo máximo é 1000") long passo) {
        return service.decrementar(nome, passo);
    }

    @DELETE
    @Path("/{nome}")
    @Operation(summary = "Remover contador (DEL)")
    public ResultadoDto<RemocaoDto> remover(
            @Parameter(description = "Nome do contador", example = "visitas")
            @PathParam("nome") @Pattern(regexp = Padroes.IDENTIFICADOR, message = Padroes.MENSAGEM_IDENTIFICADOR) String nome) {
        return service.remover(nome);
    }
}
