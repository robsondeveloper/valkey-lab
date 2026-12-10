package br.gov.mt.pjc.valkeylab.features.pubsub.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CanalDto {
    private String canal;
    private String chaveCanal;
    private long inscritos;
}
