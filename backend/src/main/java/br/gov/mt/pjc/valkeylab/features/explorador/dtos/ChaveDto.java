package br.gov.mt.pjc.valkeylab.features.explorador.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ChaveDto {
    private String chave;
    private String tipo;
    private long ttl;
}
