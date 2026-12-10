package br.gov.mt.pjc.valkeylab.features.ranking.services;

import br.gov.mt.pjc.valkeylab.features.ranking.dtos.JogadorRankingDto;
import br.gov.mt.pjc.valkeylab.features.ranking.dtos.PontuacaoRequestDto;
import br.gov.mt.pjc.valkeylab.features.ranking.dtos.RankingDto;
import br.gov.mt.pjc.valkeylab.shared.constants.Chaves;
import br.gov.mt.pjc.valkeylab.shared.dtos.RemocaoDto;
import br.gov.mt.pjc.valkeylab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.valkeylab.shared.valkey.RegistroComandos;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.sortedset.ScoreRange;
import io.quarkus.redis.datasource.sortedset.ScoredValue;
import io.quarkus.redis.datasource.sortedset.SortedSetCommands;
import io.quarkus.redis.datasource.sortedset.ZRangeArgs;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.OptionalLong;

/**
 * Ranking (leaderboard) com Sorted Set: cada membro tem um score e o Valkey mantém tudo ordenado.
 *
 * <p>Inserir/atualizar ({@code ZADD}, {@code ZINCRBY}) e descobrir a posição ({@code ZREVRANK})
 * custam O(log N) — com milhões de jogadores continua instantâneo, sem {@code ORDER BY}.
 */
@ApplicationScoped
public class RankingService {

    private static final String CHAVE = Chaves.PREFIXO + "ranking";

    @Inject
    RedisDataSource redis;

    @Inject
    RegistroComandos registro;

    private SortedSetCommands<String, String> ranking;

    @PostConstruct
    void inicializar() {
        ranking = redis.sortedSet(String.class);
    }

    public ResultadoDto<RankingDto> listar(int top) {
        registro.registrar("ZRANGE", CHAVE, "0", String.valueOf(top - 1), "REV", "WITHSCORES");
        List<ScoredValue<String>> lideres = ranking.zrangeWithScores(CHAVE, 0, top - 1, new ZRangeArgs().rev());
        List<JogadorRankingDto> jogadores = new ArrayList<>();
        for (int i = 0; i < lideres.size(); i++) {
            ScoredValue<String> lider = lideres.get(i);
            jogadores.add(new JogadorRankingDto((long) i + 1, lider.value(), Math.round(lider.score())));
        }
        registro.registrar("ZCARD", CHAVE);
        long total = ranking.zcard(CHAVE);
        return registro.resultado(new RankingDto(jogadores, total));
    }

    public ResultadoDto<JogadorRankingDto> pontuar(PontuacaoRequestDto request) {
        if (request.getPontos() == 0) {
            throw new BadRequestException("Os pontos devem ser diferentes de zero");
        }
        registro.registrar("ZINCRBY", CHAVE, String.valueOf(request.getPontos()), request.getJogador());
        double pontos = ranking.zincrby(CHAVE, request.getPontos(), request.getJogador());
        long posicao = posicao(request.getJogador()).orElse(-1) + 1;
        return registro.resultado(new JogadorRankingDto(posicao, request.getJogador(), Math.round(pontos)));
    }

    public ResultadoDto<JogadorRankingDto> buscar(String jogador) {
        registro.registrar("ZSCORE", CHAVE, jogador);
        OptionalDouble pontos = ranking.zscore(CHAVE, jogador);
        if (pontos.isEmpty()) {
            throw new NotFoundException("Jogador não encontrado no ranking");
        }
        long posicao = posicao(jogador).orElse(-1) + 1;
        return registro.resultado(new JogadorRankingDto(posicao, jogador, Math.round(pontos.getAsDouble())));
    }

    public ResultadoDto<RemocaoDto> remover(String jogador) {
        registro.registrar("ZREM", CHAVE, jogador);
        boolean removido = ranking.zrem(CHAVE, jogador) > 0;
        return registro.resultado(new RemocaoDto(CHAVE, removido));
    }

    public ResultadoDto<List<JogadorRankingDto>> buscarFaixa(long minimo, long maximo) {
        if (minimo > maximo) {
            throw new BadRequestException("O mínimo não pode ser maior que o máximo");
        }
        registro.registrar("ZRANGE", CHAVE, String.valueOf(minimo), String.valueOf(maximo), "BYSCORE", "WITHSCORES");
        List<JogadorRankingDto> jogadores = ranking
                .zrangebyscoreWithScores(CHAVE, ScoreRange.from(minimo, maximo))
                .stream()
                .map(valor -> new JogadorRankingDto(null, valor.value(), Math.round(valor.score())))
                .toList();
        return registro.resultado(jogadores);
    }

    public int popularExemplos() {
        Map<String, Double> exemplos = new LinkedHashMap<>();
        exemplos.put("ana", 1500.0);
        exemplos.put("bruno", 1320.0);
        exemplos.put("carla", 980.0);
        exemplos.put("diego", 870.0);
        exemplos.put("eduarda", 650.0);
        exemplos.put("fabio", 420.0);
        exemplos.put("gabriel", 300.0);
        List<String> comando = new ArrayList<>(List.of("ZADD", CHAVE));
        exemplos.forEach((jogador, pontos) -> {
            comando.add(String.valueOf(pontos.longValue()));
            comando.add(jogador);
        });
        registro.registrar(comando);
        ranking.zadd(CHAVE, exemplos);
        return 1;
    }

    /** ZREVRANK: posição contando do maior score (0 = primeiro lugar). */
    private OptionalLong posicao(String jogador) {
        registro.registrar("ZREVRANK", CHAVE, jogador);
        return ranking.zrevrank(CHAVE, jogador);
    }
}
