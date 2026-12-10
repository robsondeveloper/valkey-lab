package br.gov.mt.pjc.valkeylab.features.pubsub.services;

import br.gov.mt.pjc.valkeylab.features.pubsub.dtos.CanalDto;
import br.gov.mt.pjc.valkeylab.features.pubsub.dtos.MensagemChatDto;
import br.gov.mt.pjc.valkeylab.features.pubsub.dtos.MensagemRequestDto;
import br.gov.mt.pjc.valkeylab.features.pubsub.dtos.PublicacaoDto;
import br.gov.mt.pjc.valkeylab.shared.constants.Chaves;
import br.gov.mt.pjc.valkeylab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.valkeylab.shared.util.RespostaValkeyUtils;
import br.gov.mt.pjc.valkeylab.shared.valkey.RegistroComandos;
import io.quarkus.redis.datasource.ReactiveRedisDataSource;
import io.quarkus.redis.datasource.RedisDataSource;
import io.smallrye.mutiny.Multi;
import io.vertx.redis.client.Response;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Pub/Sub: o publicador envia para um canal e o Valkey entrega na hora para quem estiver inscrito.
 *
 * <p>Não há armazenamento: quem não estava inscrito no momento do {@code PUBLISH} nunca recebe a
 * mensagem ("fire and forget"). Para histórico, confirmação de leitura e reprocessamento, use Streams.
 */
@ApplicationScoped
public class PubSubService {

    private static final String PREFIXO_CANAL = Chaves.PREFIXO + "chat:";
    private static final String AUTOR_EXTERNO = "valkey-cli";

    @Inject
    RedisDataSource redis;

    @Inject
    ReactiveRedisDataSource redisReativo;

    @Inject
    RegistroComandos registro;

    @Inject
    JsonMapper json;

    public ResultadoDto<PublicacaoDto> publicar(MensagemRequestDto request) {
        String chaveCanal = PREFIXO_CANAL + request.getCanal();
        MensagemChatDto mensagem = new MensagemChatDto(
                request.getCanal(), request.getAutor().trim(), request.getTexto().trim(), LocalDateTime.now());
        String valor = json.writeValueAsString(mensagem);

        registro.registrar("PUBLISH", chaveCanal, valor);
        Response resposta = redis.execute("PUBLISH", chaveCanal, valor);
        return registro.resultado(new PublicacaoDto(request.getCanal(), chaveCanal, resposta.toLong()));
    }

    /**
     * Cada assinante (aba do navegador) abre a sua própria inscrição ({@code SUBSCRIBE}). Quando a
     * conexão SSE é fechada, o {@link Multi} é cancelado e a inscrição é desfeita automaticamente.
     */
    public Multi<MensagemChatDto> assinar(String canal) {
        String chaveCanal = PREFIXO_CANAL + canal;
        return redisReativo.pubsub(String.class)
                .subscribe(chaveCanal)
                .map(conteudo -> converter(canal, conteudo));
    }

    public ResultadoDto<List<CanalDto>> listarCanais() {
        registro.registrar("PUBSUB", "CHANNELS", PREFIXO_CANAL + "*");
        Object canaisAtivos = RespostaValkeyUtils.converter(redis.execute("PUBSUB", "CHANNELS", PREFIXO_CANAL + "*"));
        List<String> nomes = new ArrayList<>();
        if (canaisAtivos instanceof List<?> lista) {
            lista.forEach(item -> nomes.add(String.valueOf(item)));
        }
        if (nomes.isEmpty()) {
            return registro.resultado(List.of());
        }
        nomes.sort(String::compareTo);

        List<String> comando = new ArrayList<>(List.of("PUBSUB", "NUMSUB"));
        comando.addAll(nomes);
        registro.registrar(comando);
        String[] argumentos = comando.subList(1, comando.size()).toArray(String[]::new);
        Map<String, Object> inscritos = RespostaValkeyUtils.comoMapa(
                RespostaValkeyUtils.converter(redis.execute("PUBSUB", argumentos)));

        List<CanalDto> canais = nomes.stream()
                .map(nome -> new CanalDto(nome.substring(PREFIXO_CANAL.length()), nome,
                        RespostaValkeyUtils.comoLong(inscritos.get(nome))))
                .toList();
        return registro.resultado(canais);
    }

    /** Mensagens publicadas "por fora" (ex.: PUBLISH no valkey-cli) podem não ser JSON. */
    private MensagemChatDto converter(String canal, String conteudo) {
        try {
            MensagemChatDto mensagem = json.readValue(conteudo, MensagemChatDto.class);
            if (mensagem.getTexto() != null) {
                return mensagem;
            }
        } catch (RuntimeException excecao) {
            // não é JSON: segue para a mensagem de texto puro
        }
        return new MensagemChatDto(canal, AUTOR_EXTERNO, conteudo, LocalDateTime.now());
    }
}
