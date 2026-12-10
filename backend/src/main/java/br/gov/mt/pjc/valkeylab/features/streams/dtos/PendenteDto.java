package br.gov.mt.pjc.valkeylab.features.streams.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PendenteDto {
    private String id;
    private String consumidor;
    private long ociosoMs;
    private long entregas;
}
