package br.gov.mt.pjc.valkeylab.features.conjuntos.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MembroConjuntoDto {
    private String curso;
    private String aluno;
    /** false quando o SADD encontrou o aluno já inscrito ou o SREM não o encontrou. */
    private boolean alterado;
    private long total;
}
