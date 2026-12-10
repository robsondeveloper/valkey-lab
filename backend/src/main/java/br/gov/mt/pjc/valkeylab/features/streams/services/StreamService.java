package br.gov.mt.pjc.valkeylab.features.streams.services;

import br.gov.mt.pjc.valkeylab.features.streams.dtos.ConfirmacaoDto;
import br.gov.mt.pjc.valkeylab.features.streams.dtos.ConfirmacaoRequestDto;
import br.gov.mt.pjc.valkeylab.features.streams.dtos.EventoRequestDto;
import br.gov.mt.pjc.valkeylab.features.streams.dtos.GrupoStreamDto;
import br.gov.mt.pjc.valkeylab.features.streams.dtos.LeituraRequestDto;
import br.gov.mt.pjc.valkeylab.features.streams.dtos.PendenteDto;
import br.gov.mt.pjc.valkeylab.features.streams.dtos.StreamDto;
import br.gov.mt.pjc.valkeylab.shared.constants.Chaves;
import br.gov.mt.pjc.valkeylab.shared.dtos.EventoStreamDto;
import br.gov.mt.pjc.valkeylab.shared.dtos.RemocaoDto;
import br.gov.mt.pjc.valkeylab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.valkeylab.shared.util.ErroValkeyUtils;
import br.gov.mt.pjc.valkeylab.shared.util.RespostaValkeyUtils;
import br.gov.mt.pjc.valkeylab.shared.valkey.ChaveService;
import br.gov.mt.pjc.valkeylab.shared.valkey.RegistroComandos;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.stream.StreamCommands;
import io.quarkus.redis.datasource.stream.StreamMessage;
import io.quarkus.redis.datasource.stream.StreamRange;
import io.quarkus.redis.datasource.stream.XAddArgs;
import io.quarkus.redis.datasource.stream.XGroupCreateArgs;
import io.quarkus.redis.datasource.stream.XReadGroupArgs;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Streams: um log de eventos só de inclusão ("append-only"), com id ordenado por tempo.
 *
 * <p>Diferente do Pub/Sub, os eventos ficam guardados. Grupos de consumidores ({@code XGROUP})
 * dividem o trabalho: cada evento é entregue a <b>um</b> consumidor do grupo, que deve confirmar
 * o processamento com {@code XACK}. Enquanto não confirma, o evento fica na lista de pendentes
 * ({@code XPENDING}) e pode ser reprocessado se o consumidor morrer. Grupos diferentes recebem
 * todos os eventos, cada um no seu ritmo.
 */
@ApplicationScoped
public class StreamService {

    private static final String CHAVE = Chaves.PREFIXO + "stream:pedidos";
    private static final long TAMANHO_MAXIMO = 1000;
    private static final int LIMITE_PENDENTES = 50;

    @Inject
    RedisDataSource redis;

    @Inject
    RegistroComandos registro;

    @Inject
    ChaveService chaveService;

    private StreamCommands<String, String, String> streams;

    @PostConstruct
    void inicializar() {
        streams = redis.stream(String.class);
    }

    public ResultadoDto<EventoStreamDto> produzir(EventoRequestDto request) {
        return registro.resultado(adicionar(request.getCliente().trim(), request.getProduto().trim(),
                request.getValor().toPlainString()));
    }

    public ResultadoDto<StreamDto> listar(int quantidade) {
        registro.registrar("XREVRANGE", CHAVE, "+", "-", "COUNT", String.valueOf(quantidade));
        // No XREVRANGE o intervalo vem invertido: do maior id ("+") para o menor ("-")
        List<EventoStreamDto> eventos = converter(streams.xrevrange(CHAVE, StreamRange.of("+", "-"), quantidade));
        registro.registrar("XLEN", CHAVE);
        long tamanho = streams.xlen(CHAVE);
        return registro.resultado(new StreamDto(CHAVE, tamanho, eventos));
    }

    public ResultadoDto<List<GrupoStreamDto>> listarGrupos() {
        if (!chaveService.existe(CHAVE)) {
            return registro.resultado(List.of());
        }
        registro.registrar("XINFO", "GROUPS", CHAVE);
        Object resposta = RespostaValkeyUtils.converter(redis.execute("XINFO", "GROUPS", CHAVE));
        List<GrupoStreamDto> grupos = new ArrayList<>();
        if (resposta instanceof List<?> lista) {
            for (Object item : lista) {
                Map<String, Object> grupo = RespostaValkeyUtils.comoMapa(item);
                Object lag = grupo.get("lag");
                grupos.add(new GrupoStreamDto(
                        String.valueOf(grupo.get("name")),
                        RespostaValkeyUtils.comoLong(grupo.get("consumers")),
                        RespostaValkeyUtils.comoLong(grupo.get("pending")),
                        String.valueOf(grupo.get("last-delivered-id")),
                        lag == null ? null : RespostaValkeyUtils.comoLong(lag)));
            }
        }
        return registro.resultado(grupos);
    }

    /**
     * Lê eventos nunca entregues ao grupo (id especial {@code >}). Se o grupo não existir, o Valkey
     * responde NOGROUP: criamos o grupo a partir do início do stream ({@code 0}) e lemos de novo.
     */
    public ResultadoDto<List<EventoStreamDto>> ler(String grupo, LeituraRequestDto request) {
        try {
            return registro.resultado(lerDoGrupo(grupo, request));
        } catch (RuntimeException excecao) {
            if (!ErroValkeyUtils.contem(excecao, "NOGROUP")) {
                throw excecao;
            }
            criarGrupo(grupo);
            return registro.resultado(lerDoGrupo(grupo, request));
        }
    }

    public ResultadoDto<ConfirmacaoDto> confirmar(String grupo, ConfirmacaoRequestDto request) {
        List<String> comando = new ArrayList<>(List.of("XACK", CHAVE, grupo));
        comando.addAll(request.getIds());
        registro.registrar(comando);
        int confirmados = streams.xack(CHAVE, grupo, request.getIds().toArray(String[]::new));
        return registro.resultado(new ConfirmacaoDto(grupo, confirmados));
    }

    public ResultadoDto<List<PendenteDto>> listarPendentes(String grupo) {
        registro.registrar("XPENDING", CHAVE, grupo, "-", "+", String.valueOf(LIMITE_PENDENTES));
        try {
            List<PendenteDto> pendentes = streams.xpending(CHAVE, grupo, StreamRange.of("-", "+"), LIMITE_PENDENTES)
                    .stream()
                    .map(pendente -> new PendenteDto(
                            pendente.getMessageId(),
                            pendente.getConsumer(),
                            pendente.getDurationSinceLastDelivery().toMillis(),
                            pendente.getDeliveryCount()))
                    .toList();
            return registro.resultado(pendentes);
        } catch (RuntimeException excecao) {
            if (ErroValkeyUtils.contem(excecao, "NOGROUP")) {
                return registro.resultado(List.of());
            }
            throw excecao;
        }
    }

    public ResultadoDto<RemocaoDto> limpar() {
        boolean removida = chaveService.remover(CHAVE) > 0;
        return registro.resultado(new RemocaoDto(CHAVE, removida));
    }

    public int popularExemplos() {
        adicionar("Ana", "Café especial 250 g", "34.90");
        adicionar("Bruno", "Teclado mecânico", "349.00");
        adicionar("Carla", "Caneca Valkey", "49.90");
        adicionar("Diego", "Livro de estruturas de dados", "119.00");
        adicionar("Eduarda", "Kit de adesivos", "12.00");
        return 1;
    }

    private EventoStreamDto adicionar(String cliente, String produto, String valor) {
        Map<String, String> campos = new LinkedHashMap<>();
        campos.put("cliente", cliente);
        campos.put("produto", produto);
        campos.put("valor", valor);

        registro.registrar("XADD", CHAVE, "MAXLEN", "~", String.valueOf(TAMANHO_MAXIMO), "*",
                "cliente", cliente, "produto", produto, "valor", valor);
        String id = streams.xadd(CHAVE, new XAddArgs().maxlen(TAMANHO_MAXIMO).nearlyExactTrimming(), campos);
        return EventoStreamDto.de(id, campos);
    }

    private List<EventoStreamDto> lerDoGrupo(String grupo, LeituraRequestDto request) {
        registro.registrar("XREADGROUP", "GROUP", grupo, request.getConsumidor(),
                "COUNT", String.valueOf(request.getQuantidade()), "STREAMS", CHAVE, ">");
        return converter(streams.xreadgroup(grupo, request.getConsumidor(), CHAVE, ">",
                new XReadGroupArgs().count(request.getQuantidade())));
    }

    private void criarGrupo(String grupo) {
        registro.registrar("XGROUP", "CREATE", CHAVE, grupo, "0", "MKSTREAM");
        streams.xgroupCreate(CHAVE, grupo, "0", new XGroupCreateArgs().mkstream());
    }

    private List<EventoStreamDto> converter(List<StreamMessage<String, String, String>> mensagens) {
        return mensagens.stream()
                .map(mensagem -> EventoStreamDto.de(mensagem.id(), mensagem.payload()))
                .toList();
    }
}
