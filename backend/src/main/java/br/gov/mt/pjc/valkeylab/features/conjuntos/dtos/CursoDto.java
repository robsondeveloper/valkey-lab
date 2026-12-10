package br.gov.mt.pjc.valkeylab.features.conjuntos.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CursoDto {
    private String curso;
    private String chave;
    private List<String> alunos;
    private long total;
}
