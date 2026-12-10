package br.gov.mt.pjc.valkeylab.features.contadores.services;

import br.gov.mt.pjc.valkeylab.features.contadores.dtos.ContadorDto;
import br.gov.mt.pjc.valkeylab.shared.constants.Chaves;
import br.gov.mt.pjc.valkeylab.shared.dtos.RemocaoDto;
import br.gov.mt.pjc.valkeylab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.valkeylab.shared.valkey.ChaveService;
import br.gov.mt.pjc.valkeylab.shared.valkey.RegistroComandos;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.value.ValueCommands;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Contadores atômicos com INCR/DECR.
 *
 * <p>Como o Valkey executa um comando por vez, {@code INCR} nunca perde incrementos, mesmo com
 * milhares de clientes simultâneos — diferente do clássico "ler, somar 1 e gravar" feito na aplicação.
 */
@ApplicationScoped
public class ContadorService {

    private static final String PREFIXO_CHAVE = Chaves.PREFIXO + "contador:";

    @Inject
    RedisDataSource redis;

    @Inject
    RegistroComandos registro;

    @Inject
    ChaveService chaveService;

    private ValueCommands<String, String> valores;

    @PostConstruct
    void inicializar() {
        valores = redis.value(String.class);
    }

    public ResultadoDto<List<ContadorDto>> listar() {
        List<String> chaves = chaveService.listar(PREFIXO_CHAVE + "*", 100);
        if (chaves.isEmpty()) {
            return registro.resultado(List.of());
        }
        List<String> comando = new ArrayList<>();
        comando.add("MGET");
        comando.addAll(chaves);
        registro.registrar(comando);
        Map<String, String> encontrados = valores.mget(chaves.toArray(String[]::new));

        List<ContadorDto> contadores = chaves.stream()
                .map(chave -> new ContadorDto(nome(chave), chave, paraNumero(encontrados.get(chave))))
                .toList();
        return registro.resultado(contadores);
    }

    public ResultadoDto<ContadorDto> incrementar(String nome, long passo) {
        String chave = PREFIXO_CHAVE + nome;
        long valor;
        if (passo == 1) {
            registro.registrar("INCR", chave);
            valor = valores.incr(chave);
        } else {
            registro.registrar("INCRBY", chave, String.valueOf(passo));
            valor = valores.incrby(chave, passo);
        }
        return registro.resultado(new ContadorDto(nome, chave, valor));
    }

    public ResultadoDto<ContadorDto> decrementar(String nome, long passo) {
        String chave = PREFIXO_CHAVE + nome;
        long valor;
        if (passo == 1) {
            registro.registrar("DECR", chave);
            valor = valores.decr(chave);
        } else {
            registro.registrar("DECRBY", chave, String.valueOf(passo));
            valor = valores.decrby(chave, passo);
        }
        return registro.resultado(new ContadorDto(nome, chave, valor));
    }

    public ResultadoDto<RemocaoDto> remover(String nome) {
        String chave = PREFIXO_CHAVE + nome;
        boolean removida = chaveService.remover(chave) > 0;
        return registro.resultado(new RemocaoDto(chave, removida));
    }

    /** Cria contadores de exemplo; devolve a quantidade de chaves criadas. */
    public int popularExemplos() {
        Map<String, Long> exemplos = Map.of("visitas", 42L, "curtidas", 7L, "downloads", 3L);
        exemplos.forEach((nome, valor) -> {
            registro.registrar("SET", PREFIXO_CHAVE + nome, String.valueOf(valor));
            valores.set(PREFIXO_CHAVE + nome, String.valueOf(valor));
        });
        return exemplos.size();
    }

    private String nome(String chave) {
        return chave.substring(PREFIXO_CHAVE.length());
    }

    private long paraNumero(String valor) {
        try {
            return valor == null ? 0 : Long.parseLong(valor);
        } catch (NumberFormatException excecao) {
            return 0;
        }
    }
}
