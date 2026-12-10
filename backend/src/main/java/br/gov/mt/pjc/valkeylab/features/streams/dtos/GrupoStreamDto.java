package br.gov.mt.pjc.valkeylab.features.streams.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GrupoStreamDto {
    private String nome;
    private long consumidores;
    /** Entregues a algum consumidor mas ainda sem XACK. */
    private long pendentes;
    private String ultimoIdEntregue;
    /** Quantos eventos do stream o grupo ainda não leu (nulo quando o Valkey não consegue calcular). */
    private Long lag;
}
