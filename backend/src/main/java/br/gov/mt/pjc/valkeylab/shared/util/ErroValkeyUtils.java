package br.gov.mt.pjc.valkeylab.shared.util;

import io.vertx.redis.client.impl.types.ErrorType;

import java.util.Optional;

/**
 * Erros devolvidos pelo servidor (ex.: {@code WRONGTYPE}, {@code ERR unknown command}, {@code NOGROUP})
 * chegam ao Java como {@link ErrorType}, normalmente embrulhados em outra exceção.
 */
public final class ErroValkeyUtils {

    private ErroValkeyUtils() {
    }

    public static Optional<String> mensagemDoServidor(Throwable excecao) {
        Throwable atual = excecao;
        while (atual != null) {
            if (atual instanceof ErrorType erro) {
                return Optional.of(erro.toString());
            }
            atual = atual.getCause();
        }
        return Optional.empty();
    }

    public static boolean contem(Throwable excecao, String codigo) {
        return mensagemDoServidor(excecao).map(mensagem -> mensagem.startsWith(codigo)).orElse(false);
    }
}
