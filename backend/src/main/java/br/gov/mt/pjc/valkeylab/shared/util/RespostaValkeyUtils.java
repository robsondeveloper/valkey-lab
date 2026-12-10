package br.gov.mt.pjc.valkeylab.shared.util;

import io.vertx.redis.client.Response;
import io.vertx.redis.client.impl.types.MultiType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Converte a resposta "crua" do protocolo RESP (objeto {@link Response} do Vert.x) em tipos Java
 * simples (String, Number, Boolean, List, Map), prontos para virar JSON.
 *
 * <p>O cliente negocia o protocolo RESP3 com o Valkey, que possui tipos de resposta mais ricos
 * que o RESP2: mapas (ex.: HGETALL, XINFO), booleanos e números de ponto flutuante.
 */
public final class RespostaValkeyUtils {

    private RespostaValkeyUtils() {
    }

    public static Object converter(Response resposta) {
        if (resposta == null) {
            return null;
        }
        return switch (resposta.type()) {
            case SIMPLE, BULK, ERROR -> resposta.toString();
            case BOOLEAN -> resposta.toBoolean();
            case NUMBER -> resposta.toNumber();
            case MULTI, PUSH, ATTRIBUTE -> converterAgregado(resposta);
        };
    }

    /**
     * Interpreta uma resposta que pode ser mapa (RESP3) ou lista "chave, valor, chave, valor" (RESP2).
     */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> comoMapa(Object convertido) {
        if (convertido instanceof Map<?, ?> mapa) {
            return (Map<String, Object>) mapa;
        }
        Map<String, Object> mapa = new LinkedHashMap<>();
        if (convertido instanceof List<?> lista) {
            for (int i = 0; i + 1 < lista.size(); i += 2) {
                mapa.put(String.valueOf(lista.get(i)), lista.get(i + 1));
            }
        }
        return mapa;
    }

    public static long comoLong(Object valor) {
        if (valor instanceof Number numero) {
            return numero.longValue();
        }
        if (valor == null) {
            return 0;
        }
        return Long.parseLong(valor.toString());
    }

    private static Object converterAgregado(Response resposta) {
        if (resposta instanceof MultiType multi && multi.isMap()) {
            Map<String, Object> mapa = new LinkedHashMap<>();
            for (String chave : resposta.getKeys()) {
                mapa.put(chave, converter(resposta.get(chave)));
            }
            return mapa;
        }
        List<Object> lista = new ArrayList<>();
        for (Response item : resposta) {
            lista.add(converter(item));
        }
        return lista;
    }
}
