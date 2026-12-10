package br.gov.mt.pjc.valkeylab.core.exceptions;

import br.gov.mt.pjc.valkeylab.shared.util.ErroValkeyUtils;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

import java.util.Optional;
import java.util.concurrent.CompletionException;

/**
 * Converte exceções num corpo JSON simples: {@code {"status": 404, "mensagem": "..."}}.
 *
 * <p>Erros de Bean Validation continuam com o formato padrão do Quarkus (status 400 + violations).
 */
public class ManipuladorExcecoes {

    private static final Logger LOG = Logger.getLogger(ManipuladorExcecoes.class);

    @ServerExceptionMapper
    public Response mapear(WebApplicationException excecao) {
        return responder(excecao.getResponse().getStatus(), excecao.getMessage());
    }

    /**
     * O cliente bloqueante do Quarkus embrulha as falhas do Valkey em {@link CompletionException}.
     * Erros do próprio servidor (ex.: WRONGTYPE) viram 400; falhas de conexão viram 503.
     */
    @ServerExceptionMapper
    public Response mapear(CompletionException excecao) {
        Optional<String> erroServidor = ErroValkeyUtils.mensagemDoServidor(excecao);
        if (erroServidor.isPresent()) {
            return responder(400, "O Valkey recusou o comando: " + erroServidor.get());
        }
        LOG.error("Falha ao comunicar com o Valkey", excecao);
        return responder(503, "Não foi possível comunicar com o Valkey. Ele está em execução?");
    }

    private Response responder(int status, String mensagem) {
        return Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ErroDto(status, mensagem))
                .build();
    }
}
