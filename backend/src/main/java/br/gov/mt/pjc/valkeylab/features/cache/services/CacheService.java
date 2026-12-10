package br.gov.mt.pjc.valkeylab.features.cache.services;

import br.gov.mt.pjc.valkeylab.features.cache.dtos.CidadeDto;
import br.gov.mt.pjc.valkeylab.features.cache.dtos.ClimaDto;
import br.gov.mt.pjc.valkeylab.features.cache.dtos.ClimaResultadoDto;
import br.gov.mt.pjc.valkeylab.features.cache.dtos.EntradaCacheDto;
import br.gov.mt.pjc.valkeylab.features.cache.enums.CidadeEnum;
import br.gov.mt.pjc.valkeylab.shared.constants.Chaves;
import br.gov.mt.pjc.valkeylab.shared.dtos.RemocaoDto;
import br.gov.mt.pjc.valkeylab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.valkeylab.shared.integracoes.clima.ClimaApiSimulada;
import br.gov.mt.pjc.valkeylab.shared.valkey.ChaveService;
import br.gov.mt.pjc.valkeylab.shared.valkey.RegistroComandos;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.value.SetArgs;
import io.quarkus.redis.datasource.value.ValueCommands;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import tools.jackson.databind.json.JsonMapper;

import java.util.Arrays;
import java.util.List;

/**
 * Padrão cache-aside ("lazy loading"):
 * <ol>
 *   <li>tenta ler do cache ({@code GET});</li>
 *   <li>se não existir (cache miss), busca na fonte lenta;</li>
 *   <li>grava no cache com tempo de vida ({@code SET ... EX}) para as próximas leituras.</li>
 * </ol>
 * O TTL garante que o dado "envelheça" e seja renovado sozinho, sem rotina de limpeza.
 */
@ApplicationScoped
public class CacheService {

    private static final String PREFIXO_CHAVE = Chaves.PREFIXO + "cache:clima:";

    @Inject
    RedisDataSource redis;

    @Inject
    RegistroComandos registro;

    @Inject
    ChaveService chaveService;

    @Inject
    ClimaApiSimulada climaApi;

    @Inject
    JsonMapper json;

    private ValueCommands<String, String> valores;

    @PostConstruct
    void inicializar() {
        valores = redis.value(String.class);
    }

    public List<CidadeDto> listarCidades() {
        return Arrays.stream(CidadeEnum.values())
                .map(cidade -> new CidadeDto(cidade.getId(), cidade.getNome()))
                .toList();
    }

    public ResultadoDto<ClimaResultadoDto> buscarClima(String cidadeId, long ttlSegundos) {
        CidadeEnum cidade = CidadeEnum.buscarPorId(cidadeId);
        String chave = PREFIXO_CHAVE + cidade.getId();

        registro.registrar("GET", chave);
        String emCache = valores.get(chave);
        if (emCache != null) {
            ClimaDto clima = json.readValue(emCache, ClimaDto.class);
            long ttlRestante = chaveService.ttl(chave);
            return registro.resultado(new ClimaResultadoDto(ClimaResultadoDto.ORIGEM_CACHE, chave, ttlRestante, clima));
        }

        ClimaDto clima = climaApi.consultar(cidade);
        String valor = json.writeValueAsString(clima);
        registro.registrar("SET", chave, valor, "EX", String.valueOf(ttlSegundos));
        valores.set(chave, valor, new SetArgs().ex(ttlSegundos));
        return registro.resultado(new ClimaResultadoDto(ClimaResultadoDto.ORIGEM_FONTE, chave, ttlSegundos, clima));
    }

    public ResultadoDto<List<EntradaCacheDto>> listarEntradas() {
        List<EntradaCacheDto> entradas = chaveService.listar(PREFIXO_CHAVE + "*", 100).stream()
                .map(chave -> new EntradaCacheDto(chave, chave.substring(PREFIXO_CHAVE.length()), chaveService.ttl(chave)))
                .filter(entrada -> entrada.getTtlRestante() != -2)
                .toList();
        return registro.resultado(entradas);
    }

    public ResultadoDto<RemocaoDto> invalidar(String cidadeId) {
        CidadeEnum cidade = CidadeEnum.buscarPorId(cidadeId);
        String chave = PREFIXO_CHAVE + cidade.getId();
        boolean removida = chaveService.remover(chave) > 0;
        return registro.resultado(new RemocaoDto(chave, removida));
    }
}
