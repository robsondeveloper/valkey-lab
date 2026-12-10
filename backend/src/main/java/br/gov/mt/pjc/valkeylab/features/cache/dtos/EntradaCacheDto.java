package br.gov.mt.pjc.valkeylab.features.cache.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EntradaCacheDto {
    private String chave;
    private String cidadeId;
    private long ttlRestante;
}
