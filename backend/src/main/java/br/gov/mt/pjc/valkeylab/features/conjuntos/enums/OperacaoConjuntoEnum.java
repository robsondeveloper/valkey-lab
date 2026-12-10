package br.gov.mt.pjc.valkeylab.features.conjuntos.enums;

import lombok.Getter;

@Getter
public enum OperacaoConjuntoEnum {
    INTERSECAO("SINTER", "Alunos matriculados em todos os cursos"),
    UNIAO("SUNION", "Alunos matriculados em pelo menos um dos cursos"),
    DIFERENCA("SDIFF", "Alunos do primeiro curso que não estão nos demais");

    private final String comando;
    private final String descricao;

    OperacaoConjuntoEnum(String comando, String descricao) {
        this.comando = comando;
        this.descricao = descricao;
    }
}
