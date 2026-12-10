package br.gov.mt.pjc.valkeylab.shared.util;

import jakarta.ws.rs.BadRequestException;

import java.util.ArrayList;
import java.util.List;

/**
 * Formata e interpreta linhas de comando no estilo do {@code valkey-cli}.
 */
public final class ComandoUtils {

    private static final int TAMANHO_MAXIMO_ARGUMENTO = 90;

    private ComandoUtils() {
    }

    /**
     * Monta a representação textual de um comando, ex.: {@code SET lab:x '{"a": 1}' EX 30}.
     * Argumentos com espaços ou aspas são delimitados; argumentos longos são truncados.
     */
    public static String formatar(String... partes) {
        StringBuilder linha = new StringBuilder();
        for (String parte : partes) {
            if (!linha.isEmpty()) {
                linha.append(' ');
            }
            linha.append(delimitar(truncar(parte == null ? "" : parte)));
        }
        return linha.toString();
    }

    /**
     * Quebra uma linha digitada pelo usuário em argumentos, respeitando aspas simples e duplas.
     * Ex.: {@code SET "minha chave" 'valor com espaço'} → [SET, minha chave, valor com espaço].
     */
    public static List<String> tokenizar(String linha) {
        List<String> argumentos = new ArrayList<>();
        StringBuilder atual = new StringBuilder();
        boolean emArgumento = false;
        char aspas = 0;
        for (int i = 0; i < linha.length(); i++) {
            char c = linha.charAt(i);
            if (aspas != 0) {
                if (c == '\\' && i + 1 < linha.length()) {
                    char proximo = linha.charAt(++i);
                    atual.append(proximo == 'n' && aspas == '"' ? '\n' : proximo);
                } else if (c == aspas) {
                    aspas = 0;
                } else {
                    atual.append(c);
                }
            } else if (c == '"' || c == '\'') {
                aspas = c;
                emArgumento = true;
            } else if (Character.isWhitespace(c)) {
                if (emArgumento) {
                    argumentos.add(atual.toString());
                    atual.setLength(0);
                    emArgumento = false;
                }
            } else {
                atual.append(c);
                emArgumento = true;
            }
        }
        if (aspas != 0) {
            throw new BadRequestException("Aspas não fechadas no comando");
        }
        if (emArgumento) {
            argumentos.add(atual.toString());
        }
        return argumentos;
    }

    private static String truncar(String parte) {
        if (parte.length() <= TAMANHO_MAXIMO_ARGUMENTO) {
            return parte;
        }
        return parte.substring(0, TAMANHO_MAXIMO_ARGUMENTO - 1) + "…";
    }

    private static String delimitar(String parte) {
        boolean precisaDelimitar = parte.isEmpty() || parte.chars()
                .anyMatch(c -> Character.isWhitespace(c) || c == '"' || c == '\'');
        if (!precisaDelimitar) {
            return parte;
        }
        if (parte.indexOf('\'') < 0) {
            return "'" + parte + "'";
        }
        return '"' + parte.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
    }
}
