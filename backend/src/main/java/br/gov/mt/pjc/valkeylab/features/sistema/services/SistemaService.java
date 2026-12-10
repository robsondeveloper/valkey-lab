package br.gov.mt.pjc.valkeylab.features.sistema.services;

import br.gov.mt.pjc.valkeylab.features.carrinho.services.CarrinhoService;
import br.gov.mt.pjc.valkeylab.features.conjuntos.services.ConjuntoService;
import br.gov.mt.pjc.valkeylab.features.contadores.services.ContadorService;
import br.gov.mt.pjc.valkeylab.features.fila.services.FilaService;
import br.gov.mt.pjc.valkeylab.features.ranking.services.RankingService;
import br.gov.mt.pjc.valkeylab.features.sistema.dtos.ExemplosDto;
import br.gov.mt.pjc.valkeylab.features.sistema.dtos.InfoServidorDto;
import br.gov.mt.pjc.valkeylab.features.sistema.dtos.PingDto;
import br.gov.mt.pjc.valkeylab.features.streams.services.StreamService;
import br.gov.mt.pjc.valkeylab.shared.constants.Chaves;
import br.gov.mt.pjc.valkeylab.shared.dtos.LimpezaDto;
import br.gov.mt.pjc.valkeylab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.valkeylab.shared.valkey.ChaveService;
import br.gov.mt.pjc.valkeylab.shared.valkey.RegistroComandos;
import io.quarkus.redis.datasource.RedisDataSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@ApplicationScoped
public class SistemaService {

    private static final int TAMANHO_LOTE_REMOCAO = 500;
    private static final int LIMITE_CHAVES = 100_000;

    @Inject
    RedisDataSource redis;

    @Inject
    RegistroComandos registro;

    @Inject
    ChaveService chaveService;

    @Inject
    ContadorService contadorService;

    @Inject
    CarrinhoService carrinhoService;

    @Inject
    FilaService filaService;

    @Inject
    ConjuntoService conjuntoService;

    @Inject
    RankingService rankingService;

    @Inject
    StreamService streamService;

    /** INFO devolve um texto "campo:valor" por linha, agrupado em seções (# Server, # Memory...). */
    public ResultadoDto<InfoServidorDto> buscarInfo() {
        registro.registrar("INFO");
        Map<String, String> info = interpretarInfo(redis.execute("INFO").toString());
        registro.registrar("DBSIZE");
        long totalChaves = redis.execute("DBSIZE").toLong();
        long chavesLab = chaveService.listar(Chaves.TODAS, LIMITE_CHAVES).size();

        InfoServidorDto dto = new InfoServidorDto(
                info.getOrDefault("valkey_version", info.getOrDefault("redis_version", "?")),
                info.getOrDefault("server_mode", info.getOrDefault("redis_mode", "?")),
                Integer.parseInt(info.getOrDefault("tcp_port", "0")),
                Long.parseLong(info.getOrDefault("uptime_in_seconds", "0")),
                Long.parseLong(info.getOrDefault("connected_clients", "0")),
                info.getOrDefault("used_memory_human", "?"),
                info.getOrDefault("maxmemory_human", "?"),
                info.getOrDefault("maxmemory_policy", "?"),
                totalChaves,
                chavesLab,
                Long.parseLong(info.getOrDefault("total_commands_processed", "0")),
                "1".equals(info.get("aof_enabled")));
        return registro.resultado(dto);
    }

    public ResultadoDto<PingDto> ping() {
        registro.registrar("PING");
        long inicio = System.nanoTime();
        String resposta = redis.execute("PING").toString();
        double latenciaMs = Math.round((System.nanoTime() - inicio) / 10_000.0) / 100.0;
        return registro.resultado(new PingDto(resposta, latenciaMs));
    }

    public ResultadoDto<ExemplosDto> popularExemplos() {
        int criadas = contadorService.popularExemplos()
                + carrinhoService.popularExemplos()
                + filaService.popularExemplos()
                + conjuntoService.popularExemplos()
                + rankingService.popularExemplos()
                + streamService.popularExemplos();
        return registro.resultado(new ExemplosDto(criadas));
    }

    /** Remove só as chaves do laboratório (SCAN + UNLINK em lotes) — nunca FLUSHALL. */
    public ResultadoDto<LimpezaDto> limparLaboratorio() {
        List<String> chaves = chaveService.listar(Chaves.TODAS, LIMITE_CHAVES);
        long removidas = 0;
        for (int inicio = 0; inicio < chaves.size(); inicio += TAMANHO_LOTE_REMOCAO) {
            List<String> lote = chaves.subList(inicio, Math.min(chaves.size(), inicio + TAMANHO_LOTE_REMOCAO));
            removidas += chaveService.removerEmSegundoPlano(lote);
        }
        return registro.resultado(new LimpezaDto(removidas));
    }

    private Map<String, String> interpretarInfo(String texto) {
        Map<String, String> valores = new HashMap<>();
        for (String linha : texto.split("\\R")) {
            int separador = linha.indexOf(':');
            if (separador > 0 && !linha.startsWith("#")) {
                valores.put(linha.substring(0, separador).trim(), linha.substring(separador + 1).trim());
            }
        }
        return valores;
    }
}
