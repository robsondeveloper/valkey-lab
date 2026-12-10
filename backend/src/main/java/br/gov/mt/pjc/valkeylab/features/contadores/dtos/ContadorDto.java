package br.gov.mt.pjc.valkeylab.features.contadores.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ContadorDto {
    private String nome;
    private String chave;
    private long valor;
}
