package br.gov.mt.pjc.valkeylab.features.explorador.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MembroScoreDto {
    private String membro;
    private double score;
}
