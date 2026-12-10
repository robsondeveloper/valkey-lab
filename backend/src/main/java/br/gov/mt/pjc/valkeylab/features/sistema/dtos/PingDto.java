package br.gov.mt.pjc.valkeylab.features.sistema.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PingDto {
    private String resposta;
    private double latenciaMs;
}
