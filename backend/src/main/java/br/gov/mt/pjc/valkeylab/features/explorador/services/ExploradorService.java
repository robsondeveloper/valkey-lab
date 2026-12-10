package br.gov.mt.pjc.valkeylab.features.explorador.services;

import br.gov.mt.pjc.valkeylab.features.explorador.dtos.ChaveDto;
import br.gov.mt.pjc.valkeylab.features.explorador.dtos.MembroScoreDto;
import br.gov.mt.pjc.valkeylab.features.explorador.dtos.ValorChaveDto;
import br.gov.mt.pjc.valkeylab.shared.dtos.EventoStreamDto;
import br.gov.mt.pjc.valkeylab.shared.dtos.RemocaoDto;
import br.gov.mt.pjc.valkeylab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.valkeylab.shared.valkey.ChaveService;
import br.gov.mt.pjc.valkeylab.shared.valkey.RegistroComandos;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.stream.StreamRange;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.NotFoundException;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Navega pelas chaves do servidor e mostra o valor de cada uma conforme o seu tipo — cada tipo
 * tem comandos de leitura próprios (GET, HGETALL, LRANGE, SMEMBERS, ZRANGE, XRANGE).
 */
@ApplicationScoped
public class ExploradorService {

    private static final int MAXIMO_ITENS = 100;

    @Inject
    RedisDataSource redis;

    @Inject
    RegistroComandos registro;

    @Inject
    ChaveService chaveService;

    public ResultadoDto<List<ChaveDto>> listarChaves(String padrao, int limite) {
        List<ChaveDto> chaves = chaveService.listar(padrao, limite).stream()
                .map(chave -> new ChaveDto(chave, chaveService.tipo(chave), chaveService.ttl(chave)))
                .toList();
        return registro.resultado(chaves);
    }

    public ResultadoDto<ValorChaveDto> buscarValor(String chave) {
        if (!chaveService.existe(chave)) {
            throw new NotFoundException("Chave não encontrada: " + chave);
        }
        String tipo = chaveService.tipo(chave);
        long ttl = chaveService.ttl(chave);
        return registro.resultado(new ValorChaveDto(chave, tipo, ttl, lerValor(chave, tipo)));
    }

    public ResultadoDto<RemocaoDto> remover(String chave) {
        boolean removida = chaveService.remover(chave) > 0;
        return registro.resultado(new RemocaoDto(chave, removida));
    }

    private Object lerValor(String chave, String tipo) {
        String limite = String.valueOf(MAXIMO_ITENS - 1);
        return switch (tipo) {
            case "string" -> {
                registro.registrar("GET", chave);
                yield redis.value(String.class).get(chave);
            }
            case "hash" -> {
                registro.registrar("HGETALL", chave);
                Map<String, String> campos = new TreeMap<>(redis.hash(String.class).hgetall(chave));
                yield campos;
            }
            case "list" -> {
                registro.registrar("LRANGE", chave, "0", limite);
                yield redis.list(String.class).lrange(chave, 0, MAXIMO_ITENS - 1);
            }
            case "set" -> {
                registro.registrar("SMEMBERS", chave);
                yield redis.set(String.class).smembers(chave).stream().sorted().toList();
            }
            case "zset" -> {
                registro.registrar("ZRANGE", chave, "0", limite, "WITHSCORES");
                yield redis.sortedSet(String.class).zrangeWithScores(chave, 0, MAXIMO_ITENS - 1).stream()
                        .map(valor -> new MembroScoreDto(valor.value(), valor.score()))
                        .toList();
            }
            case "stream" -> {
                registro.registrar("XRANGE", chave, "-", "+", "COUNT", String.valueOf(MAXIMO_ITENS));
                yield redis.stream(String.class).xrange(chave, StreamRange.of("-", "+"), MAXIMO_ITENS).stream()
                        .map(mensagem -> EventoStreamDto.de(mensagem.id(), mensagem.payload()))
                        .toList();
            }
            default -> null;
        };
    }
}
