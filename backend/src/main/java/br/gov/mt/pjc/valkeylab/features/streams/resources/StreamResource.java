package br.gov.mt.pjc.valkeylab.features.streams.resources;

import br.gov.mt.pjc.valkeylab.features.streams.dtos.ConfirmacaoDto;
import br.gov.mt.pjc.valkeylab.features.streams.dtos.ConfirmacaoRequestDto;
import br.gov.mt.pjc.valkeylab.features.streams.dtos.EventoRequestDto;
import br.gov.mt.pjc.valkeylab.features.streams.dtos.GrupoStreamDto;
import br.gov.mt.pjc.valkeylab.features.streams.dtos.LeituraRequestDto;
import br.gov.mt.pjc.valkeylab.features.streams.dtos.PendenteDto;
import br.gov.mt.pjc.valkeylab.features.streams.dtos.StreamDto;
import br.gov.mt.pjc.valkeylab.features.streams.services.StreamService;
import br.gov.mt.pjc.valkeylab.shared.constants.Padroes;
import br.gov.mt.pjc.valkeylab.shared.dtos.EventoStreamDto;
import br.gov.mt.pjc.valkeylab.shared.dtos.RemocaoDto;
import br.gov.mt.pjc.valkeylab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.Consumes;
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
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.List;

@Path("/streams")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Streams", description = "Eventos de pedidos com XADD, grupos de consumidores, XREADGROUP e XACK")
public class StreamResource {

    @Inject
    StreamService service;

    @POST
    @Path("/eventos")
    @Operation(summary = "Produzir evento (XADD)")
    public ResultadoDto<EventoStreamDto> produzir(@RequestBody @Valid EventoRequestDto request) {
        return service.produzir(request);
    }

    @GET
    @Path("/eventos")
    @Operation(summary = "Últimos eventos (XREVRANGE + XLEN)")
    public ResultadoDto<StreamDto> listar(
            @Parameter(description = "Quantidade de eventos", example = "20")
            @QueryParam("quantidade") @DefaultValue("20")
            @Min(value = 1, message = "O mínimo é 1") @Max(value = 100, message = "O máximo é 100") int quantidade) {
        return service.listar(quantidade);
    }

    @GET
    @Path("/grupos")
    @Operation(summary = "Grupos de consumidores (XINFO GROUPS)")
    public ResultadoDto<List<GrupoStreamDto>> listarGrupos() {
        return service.listarGrupos();
    }

    @POST
    @Path("/grupos/{grupo}/leituras")
    @Operation(summary = "Ler eventos novos como consumidor de um grupo (XREADGROUP >)")
    public ResultadoDto<List<EventoStreamDto>> ler(
            @Parameter(description = "Grupo de consumidores", example = "faturamento")
            @PathParam("grupo") @Pattern(regexp = Padroes.IDENTIFICADOR, message = Padroes.MENSAGEM_IDENTIFICADOR) String grupo,
            @RequestBody @Valid LeituraRequestDto request) {
        return service.ler(grupo, request);
    }

    @POST
    @Path("/grupos/{grupo}/confirmacoes")
    @Operation(summary = "Confirmar processamento (XACK)")
    public ResultadoDto<ConfirmacaoDto> confirmar(
            @Parameter(description = "Grupo de consumidores", example = "faturamento")
            @PathParam("grupo") @Pattern(regexp = Padroes.IDENTIFICADOR, message = Padroes.MENSAGEM_IDENTIFICADOR) String grupo,
            @RequestBody @Valid ConfirmacaoRequestDto request) {
        return service.confirmar(grupo, request);
    }

    @GET
    @Path("/grupos/{grupo}/pendentes")
    @Operation(summary = "Eventos entregues e ainda não confirmados (XPENDING)")
    public ResultadoDto<List<PendenteDto>> listarPendentes(
            @Parameter(description = "Grupo de consumidores", example = "faturamento")
            @PathParam("grupo") @Pattern(regexp = Padroes.IDENTIFICADOR, message = Padroes.MENSAGEM_IDENTIFICADOR) String grupo) {
        return service.listarPendentes(grupo);
    }

    @DELETE
    @Operation(summary = "Apagar o stream e seus grupos (DEL)")
    public ResultadoDto<RemocaoDto> limpar() {
        return service.limpar();
    }
}
