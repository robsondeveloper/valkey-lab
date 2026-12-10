package br.gov.mt.pjc.valkeylab.features.explorador.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ConsoleDto {
    private String comando;
    /** Texto, número, booleano, nulo, lista ou mapa — conforme o tipo de resposta RESP. */
    private Object resposta;
    /** Erro devolvido pelo próprio Valkey (ex.: "ERR unknown command"), ou nulo. */
    private String erro;
}
