package br.gov.mt.pjc.valkeylab.shared.constants;

/**
 * Expressões regulares usadas para validar identificadores que viram parte de nomes de chaves.
 */
public final class Padroes {

    public static final String IDENTIFICADOR = "^[a-z0-9-]{1,30}$";
    public static final String MENSAGEM_IDENTIFICADOR =
            "Use de 1 a 30 caracteres: letras minúsculas, números ou hífen";

    private Padroes() {
    }
}
