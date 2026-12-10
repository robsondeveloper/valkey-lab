package br.gov.mt.pjc.valkeylab.shared.constants;

/**
 * Convenção de nomes de chaves do laboratório.
 *
 * <p>No Valkey não existem "tabelas": tudo é chave → valor. A convenção mais usada é separar
 * partes do nome com ":" ({@code objeto:id:campo}), o que facilita buscas com SCAN MATCH
 * e a visualização em ferramentas gráficas. Todas as chaves do lab começam com {@code lab:}.
 */
public final class Chaves {

    public static final String PREFIXO = "lab:";
    public static final String TODAS = PREFIXO + "*";

    private Chaves() {
    }
}
