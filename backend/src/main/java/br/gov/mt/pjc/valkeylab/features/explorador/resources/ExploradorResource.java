package br.gov.mt.pjc.valkeylab.features.explorador.resources;

import br.gov.mt.pjc.valkeylab.features.explorador.dtos.ChaveDto;
import br.gov.mt.pjc.valkeylab.features.explorador.dtos.ConsoleDto;
import br.gov.mt.pjc.valkeylab.features.explorador.dtos.ConsoleRequestDto;
import br.gov.mt.pjc.valkeylab.features.explorador.dtos.ValorChaveDto;
import br.gov.mt.pjc.valkeylab.features.explorador.services.ConsoleService;
import br.gov.mt.pjc.valkeylab.features.explorador.services.ExploradorService;
import br.gov.mt.pjc.valkeylab.shared.dtos.RemocaoDto;
import br.gov.mt.pjc.valkeylab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.List;

@Path("/explorador")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Explorador", description = "Navegação por chaves (SCAN, TYPE, TTL) e console de comandos")
public class ExploradorResource {

    @Inject
    ExploradorService service;

    @Inject
    ConsoleService consoleService;

    @GET
    @Path("/chaves")
    @Operation(summary = "Listar chaves por padrão (SCAN MATCH + TYPE + TTL)")
    public ResultadoDto<List<ChaveDto>> listarChaves(
            @Parameter(description = "Padrão glob", example = "lab:*") @QueryParam("padrao") @DefaultValue("lab:*") String padrao,
            @Parameter(description = "Máximo de chaves", example = "200")
            @QueryParam("limite") @DefaultValue("200")
            @Min(value = 1, message = "O mínimo é 1") @Max(value = 1000, message = "O máximo é 1000") int limite) {
        return service.listarChaves(padrao, limite);
    }

    @GET
    @Path("/valor")
    @Operation(summary = "Ver o valor de uma chave conforme o seu tipo")
    public ResultadoDto<ValorChaveDto> buscarValor(
            @Parameter(description = "Nome da chave", example = "lab:ranking")
            @QueryParam("chave") @NotBlank(message = "Informe a chave") String chave) {
        return service.buscarValor(chave);
    }

    @DELETE
    @Path("/chaves")
    @Operation(summary = "Remover uma chave (DEL)")
    public ResultadoDto<RemocaoDto> remover(
            @Parameter(description = "Nome da chave", example = "lab:ranking")
            @QueryParam("chave") @NotBlank(message = "Informe a chave") String chave) {
        return service.remover(chave);
    }

    @POST
    @Path("/console")
    @Operation(summary = "Executar um comando livre, como no valkey-cli")
    public ResultadoDto<ConsoleDto> executar(@RequestBody @Valid ConsoleRequestDto request) {
        return consoleService.executar(request.getComando());
    }
}
