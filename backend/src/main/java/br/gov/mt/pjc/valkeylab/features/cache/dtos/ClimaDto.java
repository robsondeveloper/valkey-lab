package br.gov.mt.pjc.valkeylab.features.cache.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ClimaDto {
    private String cidadeId;
    private String cidade;
    private double temperatura;
    private String condicao;
    private int umidade;
    private LocalDateTime consultadoEm;
}
