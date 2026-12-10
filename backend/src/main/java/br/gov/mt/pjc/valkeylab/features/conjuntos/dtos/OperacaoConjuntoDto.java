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
public class OperacaoConjuntoDto {
    private String tipo;
    private String comando;
    private List<String> cursos;
    private List<String> resultado;
}
