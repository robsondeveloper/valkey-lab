package br.gov.mt.pjc.valkeylab.features.ranking.resources;

import br.gov.mt.pjc.valkeylab.features.ranking.dtos.JogadorRankingDto;
import br.gov.mt.pjc.valkeylab.features.ranking.dtos.PontuacaoRequestDto;
import br.gov.mt.pjc.valkeylab.features.ranking.dtos.RankingDto;
import br.gov.mt.pjc.valkeylab.features.ranking.services.RankingService;
import br.gov.mt.pjc.valkeylab.shared.constants.Padroes;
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

@Path("/ranking")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Ranking (Sorted Set)", description = "Leaderboard com ZINCRBY, ZRANGE REV e ZREVRANK")
public class RankingResource {

    @Inject
    RankingService service;

    @GET
    @Operation(summary = "Top N jogadores (ZRANGE ... REV WITHSCORES)")
    public ResultadoDto<RankingDto> listar(
            @Parameter(description = "Quantidade de jogadores", example = "10")
            @QueryParam("top") @DefaultValue("10")
            @Min(value = 1, message = "O mínimo é 1") @Max(value = 100, message = "O máximo é 100") int top) {
        return service.listar(top);
    }

    @POST
    @Path("/pontuacoes")
    @Operation(summary = "Somar pontos a um jogador (ZINCRBY)")
    public ResultadoDto<JogadorRankingDto> pontuar(@RequestBody @Valid PontuacaoRequestDto request) {
        return service.pontuar(request);
    }

    @GET
    @Path("/jogadores/{jogador}")
    @Operation(summary = "Pontos e posição de um jogador (ZSCORE + ZREVRANK)")
    public ResultadoDto<JogadorRankingDto> buscar(
            @Parameter(description = "Jogador", example = "ana")
            @PathParam("jogador") @Pattern(regexp = Padroes.IDENTIFICADOR, message = Padroes.MENSAGEM_IDENTIFICADOR) String jogador) {
        return service.buscar(jogador);
    }

    @DELETE
    @Path("/jogadores/{jogador}")
    @Operation(summary = "Remover jogador do ranking (ZREM)")
    public ResultadoDto<RemocaoDto> remover(
            @Parameter(description = "Jogador", example = "ana")
            @PathParam("jogador") @Pattern(regexp = Padroes.IDENTIFICADOR, message = Padroes.MENSAGEM_IDENTIFICADOR) String jogador) {
        return service.remover(jogador);
    }

    @GET
    @Path("/faixa")
    @Operation(summary = "Jogadores numa faixa de pontos (ZRANGE ... BYSCORE)")
    public ResultadoDto<List<JogadorRankingDto>> buscarFaixa(
            @Parameter(description = "Pontuação mínima", example = "500") @QueryParam("min") @DefaultValue("0") long minimo,
            @Parameter(description = "Pontuação máxima", example = "1000") @QueryParam("max") @DefaultValue("1000") long maximo) {
        return service.buscarFaixa(minimo, maximo);
    }
}
