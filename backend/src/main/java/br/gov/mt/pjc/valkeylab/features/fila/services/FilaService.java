package br.gov.mt.pjc.valkeylab.features.fila.services;

import br.gov.mt.pjc.valkeylab.features.fila.dtos.FilaDto;
import br.gov.mt.pjc.valkeylab.features.fila.dtos.TarefaDto;
import br.gov.mt.pjc.valkeylab.features.fila.dtos.TarefaRequestDto;
import br.gov.mt.pjc.valkeylab.shared.constants.Chaves;
import br.gov.mt.pjc.valkeylab.shared.dtos.LimpezaDto;
import br.gov.mt.pjc.valkeylab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.valkeylab.shared.valkey.ChaveService;
import br.gov.mt.pjc.valkeylab.shared.valkey.RegistroComandos;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.list.ListCommands;
import io.quarkus.redis.datasource.list.Position;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Fila de tarefas com List (lista duplamente ligada: inserir/remover nas pontas é O(1)).
 *
 * <pre>
 *   LPUSH →  [ t4, t3, t2, t1 ]  → LMOVE RIGHT  (próxima a sair: t1)
 *          LEFT             RIGHT
 * </pre>
 * Entrar por uma ponta e sair pela outra = FIFO. O {@code LMOVE} move o item para a lista de
 * concluídas na mesma operação atômica: nenhuma tarefa se perde entre "tirar" e "registrar".
 * Em produção, consumidores usariam {@code BLMOVE}, que espera (bloqueia) até chegar trabalho.
 */
@ApplicationScoped
public class FilaService {

    private static final String CHAVE_PENDENTES = Chaves.PREFIXO + "fila:pendentes";
    private static final String CHAVE_CONCLUIDAS = Chaves.PREFIXO + "fila:concluidas";
    private static final int MAXIMO_CONCLUIDAS = 10;

    @Inject
    RedisDataSource redis;

    @Inject
    RegistroComandos registro;

    @Inject
    ChaveService chaveService;

    @Inject
    JsonMapper json;

    private ListCommands<String, String> listas;

    @PostConstruct
    void inicializar() {
        listas = redis.list(String.class);
    }

    public ResultadoDto<FilaDto> listar() {
        registro.registrar("LRANGE", CHAVE_PENDENTES, "0", "-1");
        List<TarefaDto> pendentes = converter(listas.lrange(CHAVE_PENDENTES, 0, -1));
        registro.registrar("LRANGE", CHAVE_CONCLUIDAS, "0", "-1");
        List<TarefaDto> concluidas = converter(listas.lrange(CHAVE_CONCLUIDAS, 0, -1));
        registro.registrar("LLEN", CHAVE_PENDENTES);
        long total = listas.llen(CHAVE_PENDENTES);
        return registro.resultado(new FilaDto(pendentes, concluidas, total));
    }

    public ResultadoDto<TarefaDto> enfileirar(TarefaRequestDto request) {
        TarefaDto tarefa = new TarefaDto(
                UUID.randomUUID().toString().substring(0, 8),
                request.getDescricao().trim(),
                request.isUrgente(),
                LocalDateTime.now());
        String valor = json.writeValueAsString(tarefa);
        if (tarefa.isUrgente()) {
            registro.registrar("RPUSH", CHAVE_PENDENTES, valor);
            listas.rpush(CHAVE_PENDENTES, valor);
        } else {
            registro.registrar("LPUSH", CHAVE_PENDENTES, valor);
            listas.lpush(CHAVE_PENDENTES, valor);
        }
        return registro.resultado(tarefa);
    }

    /** Devolve a tarefa processada ou {@code null} se a fila estiver vazia. */
    public ResultadoDto<TarefaDto> processarProxima() {
        registro.registrar("LMOVE", CHAVE_PENDENTES, CHAVE_CONCLUIDAS, "RIGHT", "LEFT");
        String valor = listas.lmove(CHAVE_PENDENTES, CHAVE_CONCLUIDAS, Position.RIGHT, Position.LEFT);
        if (valor == null) {
            return registro.resultado(null);
        }
        registro.registrar("LTRIM", CHAVE_CONCLUIDAS, "0", String.valueOf(MAXIMO_CONCLUIDAS - 1));
        listas.ltrim(CHAVE_CONCLUIDAS, 0, MAXIMO_CONCLUIDAS - 1);
        return registro.resultado(converter(valor));
    }

    public ResultadoDto<LimpezaDto> limpar() {
        int removidas = chaveService.remover(CHAVE_PENDENTES, CHAVE_CONCLUIDAS);
        return registro.resultado(new LimpezaDto(removidas));
    }

    public int popularExemplos() {
        List<String> descricoes = List.of(
                "Gerar relatório mensal", "Enviar e-mail de boas-vindas", "Redimensionar fotos", "Sincronizar estoque");
        for (String descricao : descricoes) {
            enfileirar(new TarefaRequestDto(descricao, false));
        }
        return 1;
    }

    private List<TarefaDto> converter(List<String> valores) {
        return valores.stream().map(this::converter).toList();
    }

    /** Itens inseridos "por fora" (ex.: pelo console) que não são JSON viram uma tarefa simples. */
    private TarefaDto converter(String valor) {
        try {
            return json.readValue(valor, TarefaDto.class);
        } catch (RuntimeException excecao) {
            return new TarefaDto("-", valor, false, null);
        }
    }
}
