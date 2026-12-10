package br.gov.mt.pjc.valkeylab.shared.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Envelope didático: além dos dados, devolve os comandos enviados ao Valkey e a duração total.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ResultadoDto<T> {
    private T dados;
    private List<String> comandos;
    private double duracaoMs;
}
